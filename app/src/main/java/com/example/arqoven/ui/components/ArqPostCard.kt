package com.example.arqoven.ui.components

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arqoven.data.ArqMediaItem
import com.example.arqoven.data.ArqPost
import com.example.arqoven.util.ArqMediaHelper
import com.example.arqoven.util.ArqTextUtils
import com.example.arqoven.util.ArqVoiceRecorder
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAmberContainer
import com.example.ui.theme.ArqAzureContainer
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.FireCoral
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.GreentextLime
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SlateHighlight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Native bery post card with ZERO dividers between posts, cobalt-blue accent palette,
 * NO country flag, NO fire badge next to username, Flame reaction icon (no emojis!),
 * Bookmark/Save, Share, Report button, inline reply form, and 4chan-style 2-3 reply previews.
 */
@Composable
fun ArqPostCard(
  post: ArqPost,
  currentUserId: String,
  readingScale: Float = 1.0f,
  onOpenThread: (postId: String) -> Unit,
  onToggleReaction: (ArqPost) -> Unit,
  onToggleBookmark: (ArqPost) -> Unit = {},
  onToggleSubscribe: (targetUid: String, targetName: String, currentlySubscribed: Boolean) -> Unit,
  onQuotePost: (ArqPost) -> Unit,
  onRepost: (ArqPost) -> Unit = {},
  onReportPost: (ArqPost) -> Unit = {},
  onReportUser: ((authorUid: String, authorName: String) -> Unit)? = null,
  onMessageAuthor: ((authorUid: String, authorName: String) -> Unit)? = null,
  onBlockAuthor: ((authorUid: String, authorName: String) -> Unit)? = null,
  onEditPost: (ArqPost) -> Unit,
  onDeletePost: (ArqPost) -> Unit,
  onAuthorClick: (authorUid: String) -> Unit,
  onImageClick: (post: ArqPost, imageIndex: Int) -> Unit,
  onOpenQuotedPost: (postId: String) -> Unit = onOpenThread,
  onQuickInlineReply: ((parentPost: ArqPost, replyTo: ArqPost?, text: String, media: List<ArqMediaItem>) -> Unit)? = null,
  showReplyPreviews: Boolean = true,
  isHighlighted: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val isOwner = post.authorUid == currentUserId
  var menuExpanded by remember { mutableStateOf(false) }
  var showInlineReplyForm by remember { mutableStateOf(false) }
  var inlineReplyText by remember { mutableStateOf("") }
  var inlineReplyTo by remember { mutableStateOf<ArqPost?>(null) }
  var flashedReplyId by remember { mutableStateOf<String?>(null) }
  val voiceRecorder = remember(post.id) { ArqVoiceRecorder(context) }
  var isRecordingInlineVoice by remember { mutableStateOf(false) }
  var inlineRecordingSec by remember { mutableIntStateOf(0) }
  var inlineVoiceItem by remember { mutableStateOf<ArqMediaItem?>(null) }
  var inlineVoiceError by remember { mutableStateOf<String?>(null) }

  DisposableEffect(post.id) {
    onDispose { voiceRecorder.cancel() }
  }

  val finishInlineVoice: (Boolean) -> Unit = { sendNow ->
    isRecordingInlineVoice = false
    val file = voiceRecorder.stop()
    val dur = inlineRecordingSec.coerceAtLeast(1)
    if (file != null) {
      scope.launch {
        val dataUrl = ArqMediaHelper.encodeVoiceDataUrl(file)
        file.delete()
        if (dataUrl != null) {
          val item = ArqMediaItem(type = "audio", url = dataUrl, name = "تعليق صوتي", durationSec = dur)
          if (sendNow) {
            onQuickInlineReply?.invoke(post, inlineReplyTo, inlineReplyText.trim(), listOf(item))
            inlineReplyText = ""
            inlineReplyTo = null
            inlineVoiceItem = null
            showInlineReplyForm = false
          } else {
            inlineVoiceItem = item
          }
        } else {
          inlineVoiceError = "المقطع طويل جداً"
        }
      }
    }
  }

  LaunchedEffect(isRecordingInlineVoice) {
    if (isRecordingInlineVoice) {
      inlineRecordingSec = 0
      while (isRecordingInlineVoice && inlineRecordingSec < 45) {
        delay(1_000L)
        if (isRecordingInlineVoice) inlineRecordingSec++
      }
      if (isRecordingInlineVoice) {
        finishInlineVoice(false)
      }
    }
  }

  val inlineMicLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        inlineVoiceError = null
        val started = voiceRecorder.start() != null
        isRecordingInlineVoice = started
        if (!started) inlineVoiceError = "تعذر تشغيل الميكروفون"
      } else {
        inlineVoiceError = "يرجى منح إذن الميكروفون"
      }
    }

  val urls = remember(post.content) { ArqTextUtils.extractUrls(post.content) }
  val dateFormatted = remember(post.createdAtMillis) {
    ArqTextUtils.formatFullDateArabic(post.createdAtMillis)
  }

  val flameScale by animateFloatAsState(
    targetValue = if (post.isReactedByMe) 1.22f else 1f,
    animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium),
    label = "flame_pop",
  )
  val bgHighlight by animateColorAsState(
    targetValue = if (isHighlighted) ArqAzureContainer else VoidBlack,
    animationSpec = tween(420),
    label = "post_bg_flash",
  )

  LaunchedEffect(flashedReplyId) {
    if (flashedReplyId != null) {
      delay(1800L)
      flashedReplyId = null
    }
  }

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .background(bgHighlight)
        .clickable { onOpenThread(post.parentId ?: post.id) }
        .padding(horizontal = 14.dp, vertical = 14.dp)
        .testTag("post_card_${post.id}"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // 1. Header: Avatar + Author Name (NO flame next to name, NO country!) + Follow + Menu
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      ArqAvatarImage(
        avatarSource = post.authorAvatar,
        displayName = post.authorName,
        size = 38.dp,
        isTopAuthor = false,
        modifier = Modifier.clickable { onAuthorClick(post.authorUid) },
      )

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = post.authorName,
            color = GreentextLime,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false).clickable { onAuthorClick(post.authorUid) },
          )
          if (!post.renamedFrom.isNullOrBlank()) {
            Text(
              text = "(${post.renamedFrom})",
              color = TextMuted,
              fontSize = 10.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (!isOwner) {
            Surface(
              color = if (post.isSubscribed) ArqAmberContainer else CharcoalElevated,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, if (post.isSubscribed) ArqAmber else ArqAzureLight.copy(alpha = 0.45f)),
              modifier =
                Modifier
                  .minimumInteractiveComponentSize()
                  .clickable {
                    onToggleSubscribe(post.authorUid, post.authorName, post.isSubscribed)
                  }
                  .testTag("subscribe_chip_${post.id}"),
            ) {
              Text(
                text = if (post.isSubscribed) "مؤيَّد ✓" else "تأييد",
                color = if (post.isSubscribed) ArqAzureLight else TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            if (onMessageAuthor != null) {
              Surface(
                color = CharcoalElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier =
                  Modifier
                    .minimumInteractiveComponentSize()
                    .clickable {
                      onMessageAuthor(post.authorUid, post.authorName)
                    }
                    .testTag("message_author_chip_${post.id}"),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Chat,
                    contentDescription = "مراسلة ${post.authorName}",
                    tint = ArqAzureLight,
                    modifier = Modifier.size(12.dp),
                  )
                  Text(
                    text = "مراسلة",
                    color = ArqAzureLight,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = dateFormatted,
            color = TextMuted,
            fontSize = 10.5.sp,
            fontFamily = JetBrainsMonoFamily,
          )
          Text(
            text = "#${post.shortId}",
            color = TextMuted.copy(alpha = 0.7f),
            fontSize = 10.sp,
            fontFamily = JetBrainsMonoFamily,
          )
          if (!post.country.isNullOrBlank()) {
            Surface(color = ObsidianSurface, shape = RoundedCornerShape(4.dp)) {
              Text(
                text = post.country.uppercase(),
                color = ArqAzureLight,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFamily,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
              )
            }
          }
        }
      }

      Box {
        IconButton(
          onClick = { menuExpanded = true },
          modifier = Modifier.testTag("post_menu_${post.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.MoreHoriz,
            contentDescription = "خيارات المنشور",
            tint = TextSecondary,
            modifier = Modifier.size(20.dp),
          )
        }
        DropdownMenu(
          expanded = menuExpanded,
          onDismissRequest = { menuExpanded = false },
          containerColor = SlateHighlight,
        ) {
          DropdownMenuItem(
            text = { Text("إعادة نشر", color = TextPrimary) },
            leadingIcon = { Icon(Icons.Outlined.Repeat, null, tint = ArqAzureLight, modifier = Modifier.size(18.dp)) },
            onClick = {
              menuExpanded = false
              onRepost(post)
            },
          )
          DropdownMenuItem(
            text = { Text("اقتباس", color = TextPrimary) },
            leadingIcon = { Icon(Icons.Outlined.FormatQuote, null, tint = ArqAzureLight, modifier = Modifier.size(18.dp)) },
            onClick = {
              menuExpanded = false
              onQuotePost(post)
            },
          )
          if (!isOwner && onMessageAuthor != null) {
            DropdownMenuItem(
              text = { Text("مراسلة الكاتب", color = TextPrimary) },
              leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Chat, null, tint = ArqAzureLight, modifier = Modifier.size(18.dp)) },
              onClick = {
                menuExpanded = false
                onMessageAuthor(post.authorUid, post.authorName)
              },
            )
          }
          if (isOwner && !post.isSeedPost) {
            DropdownMenuItem(
              text = { Text("تعديل", color = ArqAzureLight) },
              leadingIcon = { Icon(Icons.Outlined.Edit, null, tint = ArqAzureLight, modifier = Modifier.size(18.dp)) },
              onClick = {
                menuExpanded = false
                onEditPost(post)
              },
            )
            DropdownMenuItem(
              text = { Text("حذف", color = FireCoral) },
              leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = FireCoral, modifier = Modifier.size(18.dp)) },
              onClick = {
                menuExpanded = false
                onDeletePost(post)
              },
            )
          } else {
            DropdownMenuItem(
              text = { Text("إبلاغ عن المنشور", color = FireCoral) },
              leadingIcon = { Icon(Icons.Outlined.Flag, null, tint = FireCoral, modifier = Modifier.size(18.dp)) },
              onClick = {
                menuExpanded = false
                onReportPost(post)
              },
              modifier = Modifier.testTag("report_post_${post.id}"),
            )
            if (onReportUser != null) {
              DropdownMenuItem(
                text = { Text("إبلاغ عن الكاتب", color = FireCoral) },
                leadingIcon = { Icon(Icons.Outlined.PersonOff, null, tint = FireCoral, modifier = Modifier.size(18.dp)) },
                onClick = {
                  menuExpanded = false
                  onReportUser(post.authorUid, post.authorName)
                },
                modifier = Modifier.testTag("report_user_${post.id}"),
              )
            }
            if (onBlockAuthor != null) {
              DropdownMenuItem(
                text = { Text("حظر ${post.authorName}", color = FireCoral) },
                leadingIcon = { Icon(Icons.Outlined.Block, null, tint = FireCoral, modifier = Modifier.size(18.dp)) },
                onClick = {
                  menuExpanded = false
                  onBlockAuthor(post.authorUid, post.authorName)
                },
                modifier = Modifier.testTag("block_user_${post.id}"),
              )
            }
          }
        }
      }
    }

    // 2-6. Dynamic post layout based on media count & aspect ratio
    val imageCount = remember(post.media) { post.media.count { it.type == "image" && it.url.isNotBlank() } }
    val audioOnly = remember(post.media) { post.media.isNotEmpty() && imageCount == 0 }
    val useSideLayout =
      post.layout == "side" &&
        imageCount == 1 &&
        !audioOnly &&
        post.content.length in 1..320 &&
        post.quoted == null

    if (useSideLayout) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1.35f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          if (post.subject.isNotBlank()) {
            BeryExpandableText(
              text = post.subject,
              style =
                TextStyle(
                  color = ArqAmber,
                  fontWeight = FontWeight.Bold,
                  fontSize = (15.5f * readingScale).sp,
                  lineHeight = (22f * readingScale).sp,
                ),
              collapsedMaxLines = 2,
            )
          }
          if (post.content.isNotBlank()) {
            ArqRichText(
              text = post.content,
              readingScale = readingScale,
              collapsedMaxLines = 4,
            )
          }
          if (urls.isNotEmpty()) {
            ArqPlatformLinkRow(urls = urls)
          }
        }
        Box(modifier = Modifier.weight(1f)) {
          ArqMediaGrid(
            mediaItems = post.media,
            compact = true,
            onImageClick = { idx -> onImageClick(post, idx) },
          )
        }
      }
    } else {
      // 2. Subject
      if (post.subject.isNotBlank()) {
        BeryExpandableText(
          text = post.subject,
          style =
            TextStyle(
              color = ArqAmber,
              fontWeight = FontWeight.Bold,
              fontSize = (15.5f * readingScale).sp,
              lineHeight = (22f * readingScale).sp,
            ),
          collapsedMaxLines = 2,
        )
      }

      // 3. Body Text
      if (post.content.isNotBlank()) {
        ArqRichText(
          text = post.content,
          readingScale = readingScale,
          collapsedMaxLines = 4,
        )
      }

      // 4. Platform link buttons
      if (urls.isNotEmpty()) {
        ArqPlatformLinkRow(urls = urls)
      }

      // 5. Quoted / Reposted card with Show More
      val quoted = post.quoted
      if (quoted != null) {
        var quotedExpanded by remember(quoted.postId) { mutableStateOf(false) }
        var quotedOverflows by remember(quoted.postId) { mutableStateOf(false) }
        Surface(
          color = CharcoalElevated,
          shape = RoundedCornerShape(10.dp),
          modifier =
            Modifier
              .fillMaxWidth()
              .clickable { onOpenQuotedPost(quoted.postId) }
              .testTag("quoted_card_${post.id}"),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              text = "اقتباس من ${quoted.authorName}",
              color = ArqAzureLight,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.SemiBold,
            )
            if (quoted.subject.isNotBlank()) {
              Text(
                text = quoted.subject,
                color = ArqAmber,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = if (quotedExpanded) 4 else 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (quoted.excerpt.isNotBlank()) {
              Text(
                text = quoted.excerpt,
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = if (quotedExpanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (!quotedExpanded) quotedOverflows = it.hasVisualOverflow },
              )
              if (quotedOverflows || quotedExpanded) {
                Text(
                  text = if (quotedExpanded) "عرض أقل" else "عرض المزيد",
                  color = ArqAzureLight,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Medium,
                  modifier =
                    Modifier
                      .minimumInteractiveComponentSize()
                      .clickable { quotedExpanded = !quotedExpanded }
                      .padding(vertical = 2.dp),
                )
              }
            }
          }
        }
      }

      // 6. Media Grid (adaptive proportions for 1 / 2 / 3 / 4+ items & audio)
      if (post.media.isNotEmpty()) {
        ArqMediaGrid(
          mediaItems = post.media,
          onImageClick = { idx -> onImageClick(post, idx) },
        )
      }
    }

    // 7. Native Action Bar: Flame Reaction | Reply | Share | Save/Bookmark | Report
    Row(
      modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        // Flame reaction (NO heart, NO emoji!)
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .clickable { onToggleReaction(post) }
              .padding(horizontal = 6.dp, vertical = 6.dp)
              .testTag("react_button_${post.id}"),
        ) {
          Icon(
            imageVector = if (post.isReactedByMe) Icons.Rounded.LocalFireDepartment else Icons.Outlined.LocalFireDepartment,
            contentDescription = "إشعال التفاعل",
            tint = if (post.isReactedByMe) FlameOrange else TextSecondary,
            modifier = Modifier.size(20.dp).scale(flameScale),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "${post.reactionsCount}",
            color = if (post.isReactedByMe) FlameOrange else TextSecondary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = JetBrainsMonoFamily,
          )
        }

        // Reply button (works seamlessly on all posts including starter posts)
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .clickable {
                if (onQuickInlineReply != null) {
                  inlineReplyTo = null
                  showInlineReplyForm = !showInlineReplyForm
                } else {
                  onOpenThread(post.parentId ?: post.id)
                }
              }
              .padding(horizontal = 8.dp, vertical = 6.dp)
              .testTag("reply_button_${post.id}"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.Reply,
            contentDescription = "رد",
            tint = TextSecondary,
            modifier = Modifier.size(19.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "${post.repliesCount}",
            color = TextSecondary,
            fontSize = 12.5.sp,
            fontFamily = JetBrainsMonoFamily,
          )
        }

        // Share button (read-only view via vayval.xo.je)
        IconButton(
          onClick = {
            val shareUrl = com.example.arqoven.util.BeryShareLinks.buildPostShareUrl(post)
            val shareText = buildString {
              if (post.subject.isNotBlank()) appendLine(post.subject)
              appendLine(post.content.take(240))
              appendLine("— ${post.authorName} على Bery (مشاهدة فقط)")
              append(shareUrl)
            }
            val send =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
              }
            runCatching { context.startActivity(Intent.createChooser(send, "مشاركة عبر")) }
          },
          modifier = Modifier.testTag("share_button_${post.id}"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Share,
            contentDescription = "مشاركة",
            tint = TextSecondary,
            modifier = Modifier.size(19.dp),
          )
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = { onToggleBookmark(post) },
          modifier = Modifier.testTag("bookmark_button_${post.id}"),
        ) {
          Icon(
            imageVector = if (post.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
            contentDescription = if (post.isBookmarked) "إزالة من المحفوظات" else "حفظ المنشور",
            tint = if (post.isBookmarked) ArqAzureLight else TextSecondary,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }

    // 8. Inline Quick Reply Form (text + direct voice comments)
    AnimatedVisibility(visible = showInlineReplyForm && onQuickInlineReply != null) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .background(CharcoalElevated, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        val target = inlineReplyTo
        if (target != null) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("رد على ${target.authorName}", color = ArqAzureLight, fontSize = 11.5.sp)
            IconButton(onClick = { inlineReplyTo = null }) {
              Icon(Icons.Filled.Close, contentDescription = "إلغاء", tint = TextMuted, modifier = Modifier.size(16.dp))
            }
          }
        }
        if (isRecordingInlineVoice) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(FireCoral.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = FireCoral, modifier = Modifier.size(16.dp))
              Text(
                text = "تسجيل صوتي ${ArqTextUtils.formatDuration(inlineRecordingSec)}",
                color = FireCoral,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Button(
                onClick = { finishInlineVoice(true) },
                colors = ButtonDefaults.buttonColors(containerColor = ArqAmber, contentColor = Color.White),
                shape = RoundedCornerShape(8.dp),
              ) {
                Text("إيقاف وإرسال", fontSize = 11.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        } else if (inlineVoiceItem != null) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(ObsidianSurface, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "تعليق صوتي جاهز (${ArqTextUtils.formatDuration(inlineVoiceItem!!.durationSec)})",
              color = ArqAzureLight,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
            )
            IconButton(onClick = { inlineVoiceItem = null }) {
              Icon(Icons.Filled.Close, contentDescription = "حذف الصوت", tint = FireCoral, modifier = Modifier.size(16.dp))
            }
          }
        }
        if (!inlineVoiceError.isNullOrBlank()) {
          Text(inlineVoiceError.orEmpty(), color = FireCoral, fontSize = 11.sp)
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          IconButton(
            onClick = {
              if (isRecordingInlineVoice) {
                finishInlineVoice(false)
              } else {
                inlineMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
              }
            },
            modifier = Modifier.testTag("inline_reply_mic_${post.id}"),
          ) {
            Icon(
              imageVector = if (isRecordingInlineVoice) Icons.Filled.Stop else Icons.Filled.Mic,
              contentDescription = if (isRecordingInlineVoice) "إيقاف التسجيل" else "تعليق صوتي",
              tint = if (isRecordingInlineVoice) FireCoral else ArqAzureLight,
              modifier = Modifier.size(21.dp),
            )
          }
          OutlinedTextField(
            value = inlineReplyText,
            onValueChange = { if (it.length <= 2000) inlineReplyText = it },
            placeholder = { Text("اكتب رداً أو سجّل صوتاً...", color = TextMuted, fontSize = 12.5.sp) },
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ArqAmber,
                unfocusedBorderColor = HairlineBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = ObsidianSurface,
                unfocusedContainerColor = ObsidianSurface,
              ),
            shape = RoundedCornerShape(10.dp),
            singleLine = false,
            maxLines = 3,
            modifier = Modifier.weight(1f).testTag("inline_reply_input_${post.id}"),
          )
          val canSendInline = inlineReplyText.isNotBlank() || inlineVoiceItem != null
          IconButton(
            enabled = canSendInline,
            onClick = {
              val trimmed = inlineReplyText.trim()
              val voiceList = listOfNotNull(inlineVoiceItem)
              if (trimmed.isNotEmpty() || voiceList.isNotEmpty()) {
                onQuickInlineReply?.invoke(post, inlineReplyTo, trimmed, voiceList)
                inlineReplyText = ""
                inlineReplyTo = null
                inlineVoiceItem = null
                showInlineReplyForm = false
              }
            },
            modifier = Modifier.testTag("inline_reply_send_${post.id}"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.Send,
              contentDescription = "إرسال الرد",
              tint = if (canSendInline) ArqAmber else TextMuted,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }
    }

    // 9. 4chan-style 2-3 Compact Reply Previews under every post + Show More
    if (showReplyPreviews && post.previewReplies.isNotEmpty()) {
      var expandReplies by remember(post.id) { mutableStateOf(false) }
      val visibleReplies = if (expandReplies) post.previewReplies else post.previewReplies.take(2)
      Column(
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        visibleReplies.forEach { reply ->
          val isFlash = flashedReplyId == reply.id
          val replyBg by animateColorAsState(
            targetValue = if (isFlash) ArqAzureContainer else ObsidianSurface,
            animationSpec = tween(360),
            label = "reply_flash",
          )
          var replyExpanded by remember(reply.id) { mutableStateOf(false) }
          var replyOverflows by remember(reply.id) { mutableStateOf(false) }
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(replyBg, RoundedCornerShape(10.dp))
                .clickable {
                  if (reply.replyToId != null) {
                    flashedReplyId = reply.replyToId
                  } else {
                    onOpenThread(post.id)
                  }
                }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = reply.authorName,
                  color = GreentextLime,
                  fontWeight = FontWeight.Bold,
                  fontSize = 12.sp,
                )
                Text(
                  text = ArqTextUtils.formatRelativeTimeArabic(reply.createdAtMillis),
                  color = TextMuted,
                  fontSize = 10.sp,
                )
                Text(
                  text = reply.shortId,
                  color = TextMuted.copy(alpha = 0.65f),
                  fontSize = 9.5.sp,
                  fontFamily = JetBrainsMonoFamily,
                )
              }
              if (reply.content.isNotBlank()) {
                Text(
                  text = reply.content,
                  color = if (reply.content.trimStart().startsWith(">") && !reply.content.trimStart().startsWith(">>")) GreentextLime else TextSecondary,
                  fontSize = 12.5.sp,
                  lineHeight = 18.sp,
                  maxLines = if (replyExpanded) Int.MAX_VALUE else 3,
                  overflow = TextOverflow.Ellipsis,
                  onTextLayout = { if (!replyExpanded) replyOverflows = it.hasVisualOverflow },
                )
                if (replyOverflows || replyExpanded) {
                  Text(
                    text = if (replyExpanded) "عرض أقل" else "عرض المزيد",
                    color = ArqAzureLight,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier =
                      Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { replyExpanded = !replyExpanded }
                        .padding(vertical = 1.dp),
                  )
                }
              }
            }
            if (reply.media.any { it.type == "image" }) {
              Box(modifier = Modifier.size(48.dp)) {
                ArqMediaGrid(
                  mediaItems = reply.media.take(1),
                  compact = true,
                  onImageClick = { idx -> onImageClick(reply, idx) },
                )
              }
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (post.previewReplies.size > 2) {
            Text(
              text = if (expandReplies) "عرض أقل" else "عرض المزيد من الردود",
              color = ArqAzureLight,
              fontSize = 12.sp,
              fontWeight = FontWeight.Medium,
              modifier =
                Modifier
                  .minimumInteractiveComponentSize()
                  .clickable { expandReplies = !expandReplies }
                  .padding(horizontal = 4.dp, vertical = 2.dp),
            )
          }
          if (post.repliesCount > 2) {
            Text(
              text = "عرض كل الردود (${post.repliesCount})",
              color = ArqAzureLight,
              fontSize = 12.sp,
              fontWeight = FontWeight.Medium,
              modifier =
                Modifier
                  .minimumInteractiveComponentSize()
                  .clickable { onOpenThread(post.id) }
                  .padding(horizontal = 4.dp, vertical = 2.dp),
            )
          }
        }
      }
    }
  }
}
