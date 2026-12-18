package com.example.arqoven.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arqoven.data.BeryConversationDoc
import com.example.arqoven.data.BeryDirectMessageDoc
import com.example.arqoven.data.PublicProfileDoc
import com.example.arqoven.ui.components.ArqAvatarImage
import com.example.arqoven.ui.components.BeryExpandableText
import com.example.arqoven.ui.components.BeryVideoCallSheet
import com.example.arqoven.util.ArqTextUtils
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAmberContainer
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.FireCoral
import com.example.ui.theme.GreentextLime
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Block

data class ActiveDmTarget(val userId: String, val displayName: String)

@Composable
fun BeryMessagesScreen(
  currentUserId: String,
  conversations: List<BeryConversationDoc>,
  directoryProfiles: List<PublicProfileDoc>,
  activeTarget: ActiveDmTarget?,
  messages: List<BeryDirectMessageDoc>,
  isSending: Boolean,
  onSelectTarget: (ActiveDmTarget) -> Unit,
  onCloseChat: () -> Unit,
  onSendMessage: (targetUid: String, targetName: String, text: String) -> Unit,
  onBlockUser: ((targetUid: String, targetName: String) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  if (activeTarget != null) {
    BeryChatThreadView(
      currentUserId = currentUserId,
      target = activeTarget,
      messages = messages,
      isSending = isSending,
      onBack = onCloseChat,
      onSend = { text -> onSendMessage(activeTarget.userId, activeTarget.displayName, text) },
      onBlockUser = onBlockUser,
      modifier = modifier,
    )
    return
  }

  var convLimit by remember { mutableIntStateOf(30) }
  val visibleConversations = remember(conversations, convLimit) { conversations.take(convLimit) }

  val contactSuggestions =
    remember(directoryProfiles, currentUserId) {
      directoryProfiles.filter { it.userId != currentUserId }.take(30)
    }

  Box(modifier = modifier.fillMaxSize().background(VoidBlack)) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).align(Alignment.TopCenter),
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(key = "header") {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "الرسائل الخاصة",
            style = MaterialTheme.typography.headlineSmall,
            color = ArqAzureLight,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "تواصل مباشرة وبخصوصية مع أعضاء المجتمع",
            color = TextMuted,
            fontSize = 12.5.sp,
          )
        }
      }

      if (contactSuggestions.isNotEmpty()) {
        item(key = "contacts_row") {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("بدء محادثة جديدة", color = TextSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              items(contactSuggestions, key = { it.userId }) { profile ->
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier =
                    Modifier
                      .clickable { onSelectTarget(ActiveDmTarget(profile.userId, profile.displayName)) }
                      .padding(vertical = 4.dp)
                      .testTag("dm_contact_${profile.userId}"),
                ) {
                  ArqAvatarImage(
                    avatarSource = profile.avatarData,
                    displayName = profile.displayName,
                    size = 48.dp,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = profile.displayName.take(10),
                    color = TextPrimary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }

      if (conversations.isEmpty()) {
        item(key = "empty_dms") {
          Surface(
            color = CharcoalElevated,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.Chat,
                contentDescription = null,
                tint = ArqAzureLight,
                modifier = Modifier.size(34.dp),
              )
              Text("لا توجد محادثات بعد", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
              Text(
                text = "اضغط على أي عضو بالأعلى أو اختر «مراسلة الكاتب» من خيارات أي منشور لبدء محادثة.",
                color = TextMuted,
                fontSize = 12.5.sp,
                lineHeight = 19.sp,
              )
            }
          }
        }
      } else {
        items(visibleConversations, key = { it.id }) { conv ->
          val otherUid = conv.participants.firstOrNull { it != currentUserId } ?: return@items
          val otherName = conv.participantNames[otherUid].orEmpty().ifBlank { "عضو" }
          val timeLabel = ArqTextUtils.formatRelativeTimeArabic(conv.updatedAt?.time ?: 0L)
          Surface(
            color = CharcoalElevated,
            shape = RoundedCornerShape(14.dp),
            modifier =
              Modifier
                .fillMaxWidth()
                .clickable { onSelectTarget(ActiveDmTarget(otherUid, otherName)) }
                .testTag("dm_conv_${conv.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              ArqAvatarImage(avatarSource = null, displayName = otherName, size = 44.dp)
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(otherName, color = GreentextLime, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                  Text(timeLabel, color = TextMuted, fontSize = 11.sp)
                }
                Text(
                  text = conv.lastMessage,
                  color = TextSecondary,
                  fontSize = 12.5.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
        if (conversations.size > visibleConversations.size) {
          item(key = "conv_load_more") {
            Box(
              modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
              contentAlignment = Alignment.Center,
            ) {
              OutlinedButton(
                onClick = { convLimit += 30 },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ArqAzureLight),
                modifier = Modifier.testTag("dm_conv_load_more"),
              ) {
                Text("عرض المزيد (${visibleConversations.size} من ${conversations.size})", fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BeryChatThreadView(
  currentUserId: String,
  target: ActiveDmTarget,
  messages: List<BeryDirectMessageDoc>,
  isSending: Boolean,
  onBack: () -> Unit,
  onSend: (String) -> Unit,
  onBlockUser: ((targetUid: String, targetName: String) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  var draft by remember { mutableStateOf("") }
  var showVideoCall by remember { mutableStateOf(false) }
  var msgLimit by remember(target.userId) { mutableIntStateOf(30) }
  val visibleMessages = remember(messages, msgLimit) {
    if (messages.size > msgLimit) messages.takeLast(msgLimit) else messages
  }
  val listState = rememberLazyListState()

  LaunchedEffect(visibleMessages.size) {
    if (visibleMessages.isNotEmpty()) {
      listState.animateScrollToItem(visibleMessages.lastIndex)
    }
  }

  if (showVideoCall) {
    BeryVideoCallSheet(
      contactName = target.displayName,
      onDismiss = { showVideoCall = false },
    )
  }

  Column(
    modifier = modifier.fillMaxSize().background(VoidBlack).imePadding(),
  ) {
    // Native chat top bar
    Surface(color = ObsidianSurface, modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
            .align(Alignment.CenterHorizontally)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("dm_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = TextPrimary)
        }
        ArqAvatarImage(avatarSource = null, displayName = target.displayName, size = 36.dp)
        Column(modifier = Modifier.weight(1f)) {
          Text(target.displayName, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
          Text("محادثة خاصة ومؤمّنة", color = TextMuted, fontSize = 11.sp)
        }
        IconButton(
          onClick = { showVideoCall = true },
          modifier = Modifier.testTag("dm_start_video_call"),
        ) {
          Icon(Icons.Filled.Videocam, contentDescription = "مكالمة فيديو", tint = ArqAzureLight)
        }
        if (onBlockUser != null) {
          IconButton(
            onClick = {
              onBlockUser(target.userId, target.displayName)
              onBack()
            },
            modifier = Modifier.testTag("dm_block_user_button"),
          ) {
            Icon(Icons.Outlined.Block, contentDescription = "حظر المستخدم", tint = FireCoral)
          }
        }
      }
    }

    LazyColumn(
      state = listState,
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier =
        Modifier
          .weight(1f)
          .widthIn(max = 760.dp)
          .align(Alignment.CenterHorizontally)
          .fillMaxWidth(),
    ) {
      if (visibleMessages.isEmpty()) {
        item {
          Box(modifier = Modifier.fillParentMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
            Text("ابدأ الحديث برسالة ترحيبية", color = TextMuted, fontSize = 13.sp)
          }
        }
      } else {
        if (messages.size > visibleMessages.size) {
          item(key = "load_older_messages") {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
              OutlinedButton(
                onClick = { msgLimit += 30 },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ArqAzureLight),
                modifier = Modifier.testTag("dm_load_more_messages"),
              ) {
                Text("عرض رسائل أقدم (${visibleMessages.size} من ${messages.size})", fontSize = 12.sp)
              }
            }
          }
        }
        items(visibleMessages, key = { it.id.ifBlank { "${it.senderUid}_${it.createdAt?.time}" } }) { msg ->
          val isMine = msg.senderUid == currentUserId
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isMine) Arrangement.Start else Arrangement.End,
          ) {
            Surface(
              color = if (isMine) ArqAmberContainer else CharcoalElevated,
              shape =
                RoundedCornerShape(
                  topStart = 14.dp,
                  topEnd = 14.dp,
                  bottomStart = if (isMine) 4.dp else 14.dp,
                  bottomEnd = if (isMine) 14.dp else 4.dp,
                ),
              modifier = Modifier.widthIn(max = 280.dp),
            ) {
              Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                BeryExpandableText(
                  text = msg.text,
                  style = TextStyle(color = TextPrimary, fontSize = 14.sp, lineHeight = 20.sp),
                  collapsedMaxLines = 6,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = ArqTextUtils.formatRelativeTimeArabic(msg.createdAt?.time ?: 0L),
                  color = TextMuted,
                  fontSize = 10.sp,
                )
              }
            }
          }
        }
      }
    }

    // Composer input bar
    Surface(color = ObsidianSurface, modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
            .align(Alignment.CenterHorizontally)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = draft,
          onValueChange = { if (it.length <= 2000) draft = it },
          placeholder = { Text("اكتب رسالة...", color = TextMuted, fontSize = 13.5.sp) },
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = ArqAmber,
              unfocusedBorderColor = HairlineBorder,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
              focusedContainerColor = CharcoalElevated,
              unfocusedContainerColor = CharcoalElevated,
            ),
          shape = RoundedCornerShape(14.dp),
          maxLines = 4,
          modifier = Modifier.weight(1f).testTag("dm_input_field"),
        )
        Surface(
          color = ArqAmber,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.size(48.dp),
        ) {
          IconButton(
            onClick = {
              val clean = draft.trim()
              if (clean.isNotEmpty() && !isSending) {
                onSend(clean)
                draft = ""
              }
            },
            enabled = !isSending,
            modifier = Modifier.testTag("dm_send_button"),
          ) {
            if (isSending) {
              CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            } else {
              Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "إرسال", tint = Color.White, modifier = Modifier.size(20.dp))
            }
          }
        }
      }
    }
  }
}
