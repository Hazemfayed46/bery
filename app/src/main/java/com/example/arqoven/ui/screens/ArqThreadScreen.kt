package com.example.arqoven.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.example.arqoven.data.ArqMediaItem
import com.example.arqoven.data.ArqPost
import com.example.arqoven.ui.components.ArqAudioBubble
import com.example.arqoven.ui.components.ArqAvatarImage
import com.example.arqoven.ui.components.ArqMediaGrid
import com.example.arqoven.ui.components.ArqPlatformLinkRow
import com.example.arqoven.ui.components.ArqPostCard
import com.example.arqoven.ui.components.ArqRichText
import com.example.arqoven.util.ArqMediaHelper
import com.example.arqoven.util.ArqTextUtils
import com.example.arqoven.util.ArqVoiceRecorder
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAmberBright
import com.example.ui.theme.ArqAzure
import com.example.ui.theme.ArqAzureContainer
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.FireCoral
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.GreentextLime
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ArqThreadScreen(
  post: ArqPost?,
  replies: List<ArqPost>,
  highlightReplyId: String?,
  currentUserId: String,
  subscribedIds: Set<String> = emptySet(),
  readingScale: Float,
  onBack: () -> Unit,
  onToggleReaction: (ArqPost) -> Unit,
  onToggleBookmark: (ArqPost) -> Unit = {},
  onToggleSubscribe: (targetUid: String, targetName: String, currentlySubscribed: Boolean) -> Unit,
  onQuotePost: (ArqPost) -> Unit,
  onReportPost: (ArqPost) -> Unit = {},
  onReportUser: ((authorUid: String, authorName: String) -> Unit)? = null,
  onMessageAuthor: ((authorUid: String, authorName: String) -> Unit)? = null,
  onBlockAuthor: ((authorUid: String, authorName: String) -> Unit)? = null,
  onEditPost: (ArqPost) -> Unit,
  onDeletePost: (ArqPost) -> Unit,
  onAuthorClick: (authorUid: String) -> Unit,
  onImageClick: (post: ArqPost, imageIndex: Int) -> Unit,
  onQuickSendReply: (replyTo: ArqPost?, text: String, media: List<ArqMediaItem>) -> Unit,
  onOpenRichReplyComposer: (replyTo: ArqPost?) -> Unit,
  onOpenQuotedPost: (postId: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val listState = rememberLazyListState()
  val scope = rememberCoroutineScope()
  var quickText by remember { mutableStateOf("") }
  var replyingTo by remember { mutableStateOf<ArqPost?>(null) }
  var flashedId by remember { mutableStateOf<String?>(null) }
  var visibleRepliesLimit by remember(post?.id) { mutableIntStateOf(30) }

  val voiceRecorder = remember(post?.id) { ArqVoiceRecorder(context) }
  var isRecordingVoice by remember { mutableStateOf(false) }
  var recordingSec by remember { mutableIntStateOf(0) }
  var pendingVoiceItem by remember { mutableStateOf<ArqMediaItem?>(null) }
  var voiceError by remember { mutableStateOf<String?>(null) }

  DisposableEffect(post?.id) {
    onDispose { voiceRecorder.cancel() }
  }

  val finishVoiceRecording: (Boolean) -> Unit = { sendImmediately ->
    isRecordingVoice = false
    val file = voiceRecorder.stop()
    val dur = recordingSec.coerceAtLeast(1)
    if (file != null) {
      scope.launch {
        val dataUrl = ArqMediaHelper.encodeVoiceDataUrl(file)
        file.delete()
        if (dataUrl != null) {
          val item = ArqMediaItem(type = "audio", url = dataUrl, name = "تعليق صوتي", durationSec = dur)
          if (sendImmediately) {
            onQuickSendReply(replyingTo, quickText.trim(), listOf(item))
            quickText = ""
            replyingTo = null
            pendingVoiceItem = null
          } else {
            pendingVoiceItem = item
          }
        } else {
          voiceError = "المقطع الصوتي طويل جداً"
        }
      }
    }
  }

  LaunchedEffect(isRecordingVoice) {
    if (isRecordingVoice) {
      recordingSec = 0
      while (isRecordingVoice && recordingSec < 45) {
        delay(1_000L)
        if (isRecordingVoice) recordingSec++
      }
      if (isRecordingVoice) {
        finishVoiceRecording(false)
      }
    }
  }

  val micPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        voiceError = null
        val started = voiceRecorder.start() != null
        isRecordingVoice = started
        if (!started) voiceError = "تعذر تشغيل الميكروفون"
      } else {
        voiceError = "يرجى السماح بصلاحية الميكروفون للتسجيل"
      }
    }

  val displayedReplies = remember(replies, visibleRepliesLimit) {
    replies.take(visibleRepliesLimit)
  }

  LaunchedEffect(highlightReplyId, replies.size) {
    if (!highlightReplyId.isNullOrBlank()) {
      val idx = replies.indexOfFirst { it.id == highlightReplyId }
      if (idx >= 0) {
        if (idx >= visibleRepliesLimit) visibleRepliesLimit = idx + 1
        listState.animateScrollToItem(idx + 1)
        flashedId = highlightReplyId
        delay(2200L)
        flashedId = null
      }
    }
  }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(VoidBlack)
        .imePadding(),
  ) {
    // Top bar
    Surface(
      color = ObsidianSurface,
      border = BorderStroke(0.dp, Color.Transparent),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .widthIn(max = 760.dp)
              .align(Alignment.CenterHorizontally)
              .padding(horizontal = 6.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("thread_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = TextPrimary)
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = post?.subject?.ifBlank { "المحادثة" } ?: "المحادثة",
              style = MaterialTheme.typography.titleMedium,
              color = ArqAmberBright,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${replies.size} رد",
              style = MaterialTheme.typography.labelSmall,
              color = TextMuted,
            )
          }
        }
        HorizontalDivider(color = HairlineBorder)
      }
    }

    if (post == null) {
      Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text("تم حذف هذا المنشور أو غير موجود", color = TextSecondary)
      }
      return@Column
    }

    LazyColumn(
      state = listState,
      contentPadding = PaddingValues(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier =
        Modifier
          .weight(1f)
          .widthIn(max = 760.dp)
          .align(Alignment.CenterHorizontally)
          .fillMaxWidth(),
    ) {
      item(key = "op_${post.id}") {
        ArqPostCard(
          post = post,
          currentUserId = currentUserId,
          readingScale = readingScale,
          onOpenThread = {},
          onToggleReaction = onToggleReaction,
          onToggleBookmark = onToggleBookmark,
          onToggleSubscribe = onToggleSubscribe,
          onQuotePost = onQuotePost,
          onReportPost = onReportPost,
          onReportUser = onReportUser,
          onMessageAuthor = onMessageAuthor,
          onBlockAuthor = onBlockAuthor,
          onEditPost = onEditPost,
          onDeletePost = {
            onDeletePost(it)
            if (it.id == post.id) onBack()
          },
          onAuthorClick = onAuthorClick,
          onImageClick = onImageClick,
          onOpenQuotedPost = onOpenQuotedPost,
          showReplyPreviews = false,
        )
      }

      if (replies.isEmpty()) {
        item(key = "empty_replies") {
          Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
          ) {
            Text(
              text = "لا توجد ردود بعد. شارك رأيك بالأسفل!",
              color = TextMuted,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.padding(18.dp),
            )
          }
        }
      } else {
        items(displayedReplies, key = { it.id }) { reply ->
          val parentReply = remember(reply.replyToId, replies) {
            replies.firstOrNull { it.id == reply.replyToId }
          }
          ArqReplyCard(
            reply = reply,
            replyToTarget = parentReply,
            isHighlighted = flashedId == reply.id,
            isOwner = reply.authorUid == currentUserId,
            isSubscribed = reply.authorUid in subscribedIds,
            readingScale = readingScale,
            onToggleReaction = { onToggleReaction(reply) },
            onToggleSubscribe = { onToggleSubscribe(reply.authorUid, reply.authorName, reply.authorUid in subscribedIds) },
            onMessageAuthor = onMessageAuthor?.let { fn -> { fn(reply.authorUid, reply.authorName) } },
            onReplyToThis = { replyingTo = reply },
            onJumpToReply = { targetId ->
              val idx = replies.indexOfFirst { it.id == targetId }
              if (idx >= 0) {
                if (idx >= visibleRepliesLimit) visibleRepliesLimit = idx + 1
                scope.launch {
                  listState.animateScrollToItem(idx + 1)
                  flashedId = targetId
                  delay(1800L)
                  flashedId = null
                }
              }
            },
            onAuthorClick = { onAuthorClick(reply.authorUid) },
            onEdit = { onEditPost(reply) },
            onDelete = { onDeletePost(reply) },
            onImageClick = { idx -> onImageClick(reply, idx) },
          )
        }
        if (replies.size > displayedReplies.size) {
          item(key = "load_more_replies") {
            Box(
              modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
              contentAlignment = Alignment.Center,
            ) {
              OutlinedButton(
                onClick = { visibleRepliesLimit += 30 },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ArqAzureLight),
                modifier = Modifier.testTag("thread_load_more_replies"),
              ) {
                Text("عرض المزيد من التعليقات (${displayedReplies.size} من ${replies.size})", fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
    }

    // Bottom Reply Bar
    Surface(
      color = ObsidianSurface,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column {
        HorizontalDivider(color = HairlineBorder)
        if (replyingTo != null) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(ArqAzureContainer)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "الرد على ${replyingTo!!.authorName} (#${replyingTo!!.shortId})",
              color = ArqAzureLight,
              style = MaterialTheme.typography.bodySmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = { replyingTo = null }) {
              Icon(Icons.Filled.Close, contentDescription = "إلغاء الرد", tint = ArqAzureLight, modifier = Modifier.size(18.dp))
            }
          }
        }
        if (isRecordingVoice) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(FireCoral.copy(alpha = 0.14f))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = FireCoral, modifier = Modifier.size(18.dp))
              Text(
                text = "تسجيل تعليق صوتي... ${ArqTextUtils.formatDuration(recordingSec)} / 0:45",
                color = FireCoral,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = { finishVoiceRecording(true) },
                colors = ButtonDefaults.buttonColors(containerColor = ArqAmber, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("thread_voice_send_now_button"),
              ) {
                Text("إيقاف وإرسال", fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        } else if (pendingVoiceItem != null) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(CharcoalElevated)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(modifier = Modifier.weight(1f)) {
              ArqAudioBubble(item = pendingVoiceItem!!)
            }
            IconButton(onClick = { pendingVoiceItem = null }) {
              Icon(Icons.Filled.Close, contentDescription = "حذف التعليق الصوتي", tint = FireCoral, modifier = Modifier.size(18.dp))
            }
          }
        }
        if (!voiceError.isNullOrBlank()) {
          Text(
            text = voiceError.orEmpty(),
            color = FireCoral,
            fontSize = 11.5.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
          )
        }
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .widthIn(max = 760.dp)
              .align(Alignment.CenterHorizontally)
              .padding(horizontal = 6.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          IconButton(
            onClick = { onOpenRichReplyComposer(replyingTo) },
            modifier = Modifier.testTag("thread_attach_composer_button"),
          ) {
            Icon(Icons.Outlined.AttachFile, contentDescription = "إرفاق صورة أو ملف", tint = ArqAzureLight)
          }
          IconButton(
            onClick = {
              if (isRecordingVoice) {
                finishVoiceRecording(false)
              } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
              }
            },
            modifier = Modifier.testTag("thread_mic_reply_button"),
          ) {
            Icon(
              imageVector = if (isRecordingVoice) Icons.Filled.Stop else Icons.Filled.Mic,
              contentDescription = if (isRecordingVoice) "إيقاف التسجيل" else "تعليق صوتي",
              tint = if (isRecordingVoice) FireCoral else ArqAzureLight,
            )
          }
          OutlinedTextField(
            value = quickText,
            onValueChange = { if (it.length <= 4000) quickText = it },
            placeholder = { Text("اكتب تعليقاً أو سجّل صوتاً...", color = TextMuted) },
            maxLines = 4,
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ArqAmber,
                unfocusedBorderColor = HairlineBorder,
                focusedContainerColor = CharcoalElevated,
                unfocusedContainerColor = CharcoalElevated,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = ArqAmber,
              ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f).testTag("thread_reply_input"),
          )
          val canSend = quickText.isNotBlank() || pendingVoiceItem != null
          IconButton(
            enabled = canSend,
            onClick = {
              val body = quickText.trim()
              val mediaList = listOfNotNull(pendingVoiceItem)
              if (body.isNotEmpty() || mediaList.isNotEmpty()) {
                onQuickSendReply(replyingTo, body, mediaList)
                quickText = ""
                replyingTo = null
                pendingVoiceItem = null
              }
            },
            modifier = Modifier.testTag("thread_send_reply_button"),
          ) {
            Icon(
              Icons.AutoMirrored.Filled.Send,
              contentDescription = "إرسال التعليق",
              tint = if (canSend) ArqAmber else TextMuted,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ArqReplyCard(
  reply: ArqPost,
  replyToTarget: ArqPost?,
  isHighlighted: Boolean,
  isOwner: Boolean,
  isSubscribed: Boolean,
  readingScale: Float,
  onToggleReaction: () -> Unit,
  onToggleSubscribe: () -> Unit,
  onMessageAuthor: (() -> Unit)?,
  onReplyToThis: () -> Unit,
  onJumpToReply: (String) -> Unit,
  onAuthorClick: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onImageClick: (Int) -> Unit,
) {
  val bg by animateColorAsState(
    targetValue = if (isHighlighted) ArqAmber.copy(alpha = 0.16f) else CharcoalElevated,
    animationSpec = tween(420),
    label = "reply_flash_bg",
  )
  val border by animateColorAsState(
    targetValue = if (isHighlighted) ArqAmber else HairlineBorder,
    animationSpec = tween(420),
    label = "reply_flash_border",
  )
  val urls = remember(reply.content) { ArqTextUtils.extractUrls(reply.content) }

  Surface(
    color = bg,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, border),
    modifier = Modifier.fillMaxWidth().padding(start = if (reply.replyToId != null) 16.dp else 0.dp),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ArqAvatarImage(
          avatarSource = reply.authorAvatar,
          displayName = reply.authorName,
          size = 32.dp,
          isTopAuthor = false,
          modifier = Modifier.clickable(onClick = onAuthorClick),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = reply.authorName,
              color = GreentextLime,
              fontWeight = FontWeight.Bold,
              style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false).clickable(onClick = onAuthorClick),
            )
            if (!isOwner) {
              Surface(
                color = if (isSubscribed) ArqAzureContainer else ObsidianSurface,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (isSubscribed) ArqAmber else ArqAzureLight.copy(alpha = 0.45f)),
                modifier = Modifier.minimumInteractiveComponentSize().clickable(onClick = onToggleSubscribe),
              ) {
                Text(
                  text = if (isSubscribed) "مؤيَّد ✓" else "تأييد",
                  color = if (isSubscribed) ArqAzureLight else TextPrimary,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
              if (onMessageAuthor != null) {
                Surface(
                  color = ObsidianSurface,
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, HairlineBorder),
                  modifier = Modifier.minimumInteractiveComponentSize().clickable(onClick = onMessageAuthor),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  ) {
                    Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = "مراسلة", tint = ArqAzureLight, modifier = Modifier.size(11.dp))
                    Text("مراسلة", color = ArqAzureLight, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                  }
                }
              }
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(ArqTextUtils.formatRelativeTimeArabic(reply.createdAtMillis), color = TextMuted, style = MaterialTheme.typography.labelSmall)
            Text("#${reply.shortId}", color = ArqAzureLight.copy(alpha = 0.7f), fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall)
          }
        }
        if (isOwner && !reply.isSeedPost) {
          IconButton(onClick = onEdit) {
            Icon(Icons.Outlined.Edit, contentDescription = "تعديل الرد", tint = TextSecondary, modifier = Modifier.size(18.dp))
          }
          IconButton(onClick = onDelete) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف الرد", tint = FireCoral, modifier = Modifier.size(18.dp))
          }
        }
      }

      if (replyToTarget != null) {
        Surface(
          color = ArqAzureContainer,
          shape = RoundedCornerShape(8.dp),
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .clickable { onJumpToReply(replyToTarget.id) },
        ) {
          Text(
            text = ">>${replyToTarget.shortId} • ${replyToTarget.authorName}",
            color = ArqAzureLight,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      if (reply.content.isNotBlank()) {
        ArqRichText(text = reply.content, readingScale = readingScale, collapsedMaxLines = 4)
      }

      if (urls.isNotEmpty()) {
        ArqPlatformLinkRow(urls = urls)
      }

      if (reply.media.isNotEmpty()) {
        ArqMediaGrid(mediaItems = reply.media, onImageClick = onImageClick)
      }

      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          color = if (reply.isReactedByMe) FlameOrange.copy(alpha = 0.14f) else Color.Transparent,
          shape = RoundedCornerShape(8.dp),
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .clickable(onClick = onToggleReaction)
              .testTag("reply_like_${reply.id}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = if (reply.isReactedByMe) Icons.Rounded.LocalFireDepartment else Icons.Outlined.LocalFireDepartment,
              contentDescription = "إشعال الرد",
              tint = if (reply.isReactedByMe) FlameOrange else TextSecondary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "${reply.reactionsCount}",
              color = if (reply.isReactedByMe) FlameOrange else TextSecondary,
              fontFamily = JetBrainsMonoFamily,
              fontSize = 11.sp,
            )
          }
        }
        Surface(
          color = Color.Transparent,
          shape = RoundedCornerShape(8.dp),
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .clickable(onClick = onReplyToThis)
              .testTag("reply_to_${reply.id}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Reply,
              contentDescription = "رد متداخل",
              tint = ArqAzureLight,
              modifier = Modifier.size(16.dp),
            )
            Text("رد", color = ArqAzureLight, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }
  }
}
