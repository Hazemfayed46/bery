package com.example.arqoven.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.arqoven.data.ArqPost
import com.example.arqoven.data.BeryConversationDoc
import com.example.arqoven.data.PublicProfileDoc
import com.example.arqoven.util.ArqMediaHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LiveFriendChatTarget(
  val uid: String,
  val name: String,
  val lastMessage: String,
)

object BeryLiveDeckStore {
  private val _posts = MutableStateFlow<List<ArqPost>>(emptyList())
  val posts: StateFlow<List<ArqPost>> = _posts.asStateFlow()

  private val _myProfile = MutableStateFlow<PublicProfileDoc?>(null)
  val myProfile: StateFlow<PublicProfileDoc?> = _myProfile.asStateFlow()

  private val _currentIndex = MutableStateFlow(0)
  val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

  private val _friends = MutableStateFlow<List<LiveFriendChatTarget>>(emptyList())
  val friends: StateFlow<List<LiveFriendChatTarget>> = _friends.asStateFlow()

  private val _friendIndex = MutableStateFlow(0)
  val friendIndex: StateFlow<Int> = _friendIndex.asStateFlow()

  var currentUserId: String? = null
  var userEmail: String? = null
  var googleDisplayName: String? = null

  @Volatile var onRefreshRequested: (() -> Unit)? = null

  fun updateSnapshot(
    posts: List<ArqPost>,
    myProfile: PublicProfileDoc?,
    userId: String?,
    conversations: List<BeryConversationDoc> = emptyList(),
    profiles: List<PublicProfileDoc> = emptyList(),
  ) {
    _posts.value = posts
    _myProfile.value = myProfile
    currentUserId = userId
    if (posts.isNotEmpty()) {
      _currentIndex.value = _currentIndex.value.coerceIn(0, posts.lastIndex)
    } else {
      _currentIndex.value = 0
    }

    val convTargets =
      conversations.mapNotNull { conv ->
        val otherUid = conv.participants.firstOrNull { it != userId } ?: return@mapNotNull null
        val name = conv.participantNames[otherUid].orEmpty().ifBlank { "صديق" }
        LiveFriendChatTarget(otherUid, name, conv.lastMessage)
      }
    val extraProfiles =
      profiles
        .filter { p -> p.userId != userId && !p.userId.startsWith("seed_") && convTargets.none { it.uid == p.userId } }
        .take(12)
        .map { LiveFriendChatTarget(it.userId, it.displayName, "ابدأ محادثة خاصة") }
    val merged = convTargets + extraProfiles
    _friends.value = merged
    if (merged.isNotEmpty()) {
      _friendIndex.value = _friendIndex.value.coerceIn(0, merged.lastIndex)
    } else {
      _friendIndex.value = 0
    }
  }

  fun triggerRefresh() {
    onRefreshRequested?.invoke()
    val current = _posts.value
    if (current.size > 1) {
      _currentIndex.value = (_currentIndex.value + 1) % current.size
    }
  }

  fun currentPost(): ArqPost? {
    val list = _posts.value
    if (list.isEmpty()) return null
    val idx = _currentIndex.value.coerceIn(0, list.lastIndex)
    return list[idx]
  }

  fun moveNext(): ArqPost? {
    val list = _posts.value
    if (list.isEmpty()) return null
    _currentIndex.value = (_currentIndex.value + 1) % list.size
    return list[_currentIndex.value]
  }

  fun movePrev(): ArqPost? {
    val list = _posts.value
    if (list.isEmpty()) return null
    _currentIndex.value = (_currentIndex.value - 1 + list.size) % list.size
    return list[_currentIndex.value]
  }

  fun currentFriend(): LiveFriendChatTarget? {
    val list = _friends.value
    if (list.isEmpty()) return null
    val idx = _friendIndex.value.coerceIn(0, list.lastIndex)
    return list[idx]
  }

  fun moveNextFriend(): LiveFriendChatTarget? {
    val list = _friends.value
    if (list.isEmpty()) return null
    _friendIndex.value = (_friendIndex.value + 1) % list.size
    return list[_friendIndex.value]
  }

  fun appendFriendLastMessageLocally(targetUid: String, message: String) {
    _friends.value =
      _friends.value.map { f ->
        if (f.uid == targetUid) f.copy(lastMessage = "أنت: $message") else f
      }
  }

  fun markReactionLocally(postId: String, nowReacted: Boolean) {
    _posts.value =
      _posts.value.map { p ->
        if (p.id != postId) p
        else {
          val delta = when {
            nowReacted && !p.isReactedByMe -> 1
            !nowReacted && p.isReactedByMe -> -1
            else -> 0
          }
          p.copy(
            isReactedByMe = nowReacted,
            reactionsCount = (p.reactionsCount + delta).coerceAtLeast(0),
          )
        }
      }
  }
}

object BeryNotificationHelper {
  const val CHANNEL_SOCIAL = "bery_social_alerts"
  const val CHANNEL_DECK = "bery_quick_deck"
  const val CHANNEL_BUBBLE = "bery_floating_bubble"

  const val DECK_NOTIFICATION_ID = 9001
  const val BUBBLE_NOTIFICATION_ID = 9002
  const val QUICK_POST_NOTIFICATION_ID = 9003
  const val FRIEND_CHAT_NOTIFICATION_ID = 9004
  private const val GROUP_KEY_DECK = "com.example.bery.DECK_GROUP"

  const val ACTION_LIKE = "com.example.bery.ACTION_LIKE"
  const val ACTION_COMMENT = "com.example.bery.ACTION_COMMENT"
  const val ACTION_NEW_POST = "com.example.bery.ACTION_NEW_POST"
  const val ACTION_NEXT = "com.example.bery.ACTION_NEXT"
  const val ACTION_PREV = "com.example.bery.ACTION_PREV"
  const val ACTION_REFRESH = "com.example.bery.ACTION_REFRESH"
  const val ACTION_NEXT_FRIEND = "com.example.bery.ACTION_NEXT_FRIEND"
  const val ACTION_SEND_DM = "com.example.bery.ACTION_SEND_DM"

  const val EXTRA_POST_ID = "extra_post_id"
  const val EXTRA_NOTIF_ID = "extra_notif_id"
  const val EXTRA_TARGET_UID = "extra_target_uid"
  const val EXTRA_TARGET_NAME = "extra_target_name"
  const val KEY_COMMENT_TEXT = "key_comment_text"
  const val KEY_NEW_POST_TEXT = "key_new_post_text"
  const val KEY_DM_TEXT = "key_dm_text"

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    val social =
      NotificationChannel(
        CHANNEL_SOCIAL,
        context.getString(R.string.notif_channel_social),
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = "تنبيهات منشورات المؤيدين والردود والاقتباسات والوسائط"
      }

    val deck =
      NotificationChannel(
        CHANNEL_DECK,
        context.getString(R.string.notif_channel_deck),
        NotificationManager.IMPORTANCE_LOW,
      ).apply {
        description = "تصفح وتحديث المنشورات والوسائط والدردشة مع الأصدقاء من الإشعارات"
        setShowBadge(false)
      }

    val bubble =
      NotificationChannel(
        CHANNEL_BUBBLE,
        context.getString(R.string.notif_channel_bubble),
        NotificationManager.IMPORTANCE_LOW,
      ).apply {
        description = "إشعار خدمة الدائرة العائمة فوق التطبيقات"
        setShowBadge(false)
      }

    manager.createNotificationChannel(social)
    manager.createNotificationChannel(deck)
    manager.createNotificationChannel(bubble)
  }

  fun canPostNotifications(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
      PackageManager.PERMISSION_GRANTED
  }

  private fun firstImageBitmap(context: Context, post: ArqPost?): Bitmap? {
    val firstImg = post?.media?.firstOrNull { it.type == "image" && it.url.isNotBlank() } ?: return null
    return ArqMediaHelper.resolvePreviewBitmap(context, firstImg.url, maxDimension = 720)
  }

  private fun openAppIntent(context: Context, postId: String? = null, replyId: String? = null): PendingIntent {
    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        if (!postId.isNullOrBlank()) putExtra("bery_post_id", postId)
        if (!replyId.isNullOrBlank()) putExtra("bery_reply_id", replyId)
      }
    return PendingIntent.getActivity(
      context,
      (postId ?: "home").hashCode(),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun actionPendingIntent(
    context: Context,
    action: String,
    requestCode: Int,
    postId: String?,
    notifId: Int,
    mutable: Boolean = false,
    targetUid: String? = null,
    targetName: String? = null,
  ): PendingIntent {
    val intent =
      Intent(context, BeryNotificationReceiver::class.java).apply {
        this.action = action
        postId?.let { putExtra(EXTRA_POST_ID, it) }
        targetUid?.let { putExtra(EXTRA_TARGET_UID, it) }
        targetName?.let { putExtra(EXTRA_TARGET_NAME, it) }
        putExtra(EXTRA_NOTIF_ID, notifId)
      }
    val flags =
      PendingIntent.FLAG_UPDATE_CURRENT or
        if (mutable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE
        else PendingIntent.FLAG_IMMUTABLE
    return PendingIntent.getBroadcast(context, requestCode, intent, flags)
  }

  fun postFollowedPostAlert(context: Context, post: ArqPost) {
    if (!canPostNotifications(context)) return
    ensureChannels(context)
    val notifId = ("follow_${post.id}").hashCode()
    val title = "bery - نشر المؤيَّد ${post.authorName}"
    val body =
      buildString {
        if (post.subject.isNotBlank()) appendLine(post.subject)
        append(post.content.ifBlank { "أرفق وسائط جديدة" }.take(220))
      }

    val likeAction =
      NotificationCompat.Action.Builder(
        0,
        if (post.isReactedByMe) "مشتعل (${post.reactionsCount})" else "إشعال (${post.reactionsCount})",
        actionPendingIntent(context, ACTION_LIKE, notifId + 1, post.id, notifId),
      ).build()

    val commentRemoteInput =
      RemoteInput.Builder(KEY_COMMENT_TEXT)
        .setLabel("اكتب تعليقك...")
        .build()

    val commentAction =
      NotificationCompat.Action.Builder(
        0,
        "تعليق",
        actionPendingIntent(context, ACTION_COMMENT, notifId + 2, post.id, notifId, mutable = true),
      ).addRemoteInput(commentRemoteInput).build()

    val nextAction =
      NotificationCompat.Action.Builder(
        0,
        "التالي",
        actionPendingIntent(context, ACTION_NEXT, notifId + 3, post.id, DECK_NOTIFICATION_ID),
      ).build()

    val builder =
      NotificationCompat.Builder(context, CHANNEL_SOCIAL)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(openAppIntent(context, post.parentId ?: post.id))
        .setAutoCancel(true)
        .addAction(likeAction)
        .addAction(commentAction)
        .addAction(nextAction)

    val bitmap = firstImageBitmap(context, post)
    if (bitmap != null) {
      builder.setLargeIcon(bitmap)
      builder.setStyle(
        NotificationCompat.BigPictureStyle()
          .bigPicture(bitmap)
          .bigLargeIcon(null as Bitmap?)
          .setSummaryText(body),
      )
    } else {
      builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
    }

    runCatching { NotificationManagerCompat.from(context).notify(notifId, builder.build()) }
  }

  fun postSocialInteractionAlert(
    context: Context,
    notifKey: String,
    fromName: String,
    verb: String,
    content: String,
    postId: String,
    replyId: String?,
    linkedPost: ArqPost? = null,
  ) {
    if (!canPostNotifications(context)) return
    ensureChannels(context)
    val notifId = notifKey.hashCode()
    val commentInput = RemoteInput.Builder(KEY_COMMENT_TEXT).setLabel("رد سريع...").build()
    val replyAction =
      NotificationCompat.Action.Builder(
        0,
        "رد سريع",
        actionPendingIntent(context, ACTION_COMMENT, notifId + 1, postId, notifId, mutable = true),
      ).addRemoteInput(commentInput).build()

    val builder =
      NotificationCompat.Builder(context, CHANNEL_SOCIAL)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle("$fromName $verb")
        .setContentText(content)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(openAppIntent(context, postId, replyId))
        .setAutoCancel(true)
        .addAction(replyAction)

    val bitmap = firstImageBitmap(context, linkedPost)
    if (bitmap != null) {
      builder.setLargeIcon(bitmap)
      builder.setStyle(
        NotificationCompat.BigPictureStyle()
          .bigPicture(bitmap)
          .bigLargeIcon(null as Bitmap?)
          .setSummaryText(content),
      )
    } else {
      builder.setStyle(NotificationCompat.BigTextStyle().bigText(content))
    }

    runCatching { NotificationManagerCompat.from(context).notify(notifId, builder.build()) }
  }

  /**
   * Ongoing interactive notification deck:
   * 1) Current Post with BigPictureStyle media preview + Flame + Inline Comment + Next
   * 2) Refresh + Previous + Quick New Post
   * 3) Friend Chat notification with inline RemoteInput DM reply + Switch Friend
   */
  fun showOrUpdateQuickDeck(context: Context, statusBanner: String? = null) {
    if (!canPostNotifications(context)) return
    ensureChannels(context)
    val list = BeryLiveDeckStore.posts.value
    val post = BeryLiveDeckStore.currentPost()
    val idx = BeryLiveDeckStore.currentIndex.value

    val title =
      if (post == null) "bery - النشر السريع"
      else "bery (${idx + 1}/${list.size}) - ${post.authorName}"

    val hasAudio = post?.media?.any { it.type == "audio" } == true
    val body =
      buildString {
        if (!statusBanner.isNullOrBlank()) {
          appendLine(statusBanner)
        }
        if (post == null) {
          append("اضغط «نشر سريع» لإضافة منشور جديد من الإشعارات.")
        } else {
          if (post.subject.isNotBlank()) appendLine(post.subject)
          append(post.content.ifBlank { "منشور وسائط" }.take(220))
          if (hasAudio) append("\nيتضمن مقطعاً صوتياً")
          append("\nالتفاعل: ${post.reactionsCount}   الردود: ${post.repliesCount}")
        }
      }

    val builder =
      NotificationCompat.Builder(context, CHANNEL_DECK)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setContentIntent(openAppIntent(context, post?.parentId ?: post?.id))
        .setGroup(GROUP_KEY_DECK)
        .setSortKey("0")

    val bitmap = firstImageBitmap(context, post)
    if (bitmap != null) {
      builder.setLargeIcon(bitmap)
      builder.setStyle(
        NotificationCompat.BigPictureStyle()
          .bigPicture(bitmap)
          .bigLargeIcon(null as Bitmap?)
          .setSummaryText(body),
      )
    } else {
      builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
    }

    if (post != null) {
      val likeAction =
        NotificationCompat.Action.Builder(
          0,
          if (post.isReactedByMe) "مشتعل (${post.reactionsCount})" else "إشعال (${post.reactionsCount})",
          actionPendingIntent(context, ACTION_LIKE, 4101, post.id, DECK_NOTIFICATION_ID),
        ).build()

      val commentInput = RemoteInput.Builder(KEY_COMMENT_TEXT).setLabel("اكتب تعليقاً...").build()
      val commentAction =
        NotificationCompat.Action.Builder(
          0,
          "تعليق",
          actionPendingIntent(context, ACTION_COMMENT, 4102, post.id, DECK_NOTIFICATION_ID, mutable = true),
        ).addRemoteInput(commentInput).build()

      val nextAction =
        NotificationCompat.Action.Builder(
          0,
          "التالي",
          actionPendingIntent(context, ACTION_NEXT, 4103, post.id, DECK_NOTIFICATION_ID),
        ).build()

      builder.addAction(likeAction)
      builder.addAction(commentAction)
      builder.addAction(nextAction)
    } else {
      val newPostInput = RemoteInput.Builder(KEY_NEW_POST_TEXT).setLabel("اكتب منشورك الجديد...").build()
      val newPostAction =
        NotificationCompat.Action.Builder(
          0,
          "نشر سريع",
          actionPendingIntent(context, ACTION_NEW_POST, 4104, null, DECK_NOTIFICATION_ID, mutable = true),
        ).addRemoteInput(newPostInput).build()
      builder.addAction(newPostAction)
    }

    runCatching { NotificationManagerCompat.from(context).notify(DECK_NOTIFICATION_ID, builder.build()) }

    if (post != null) {
      val prevAction =
        NotificationCompat.Action.Builder(
          0,
          "السابق",
          actionPendingIntent(context, ACTION_PREV, 4105, post.id, DECK_NOTIFICATION_ID),
        ).build()

      val refreshAction =
        NotificationCompat.Action.Builder(
          0,
          "تحديث",
          actionPendingIntent(context, ACTION_REFRESH, 4107, post.id, DECK_NOTIFICATION_ID),
        ).build()

      val newPostInput = RemoteInput.Builder(KEY_NEW_POST_TEXT).setLabel("اكتب منشورك الجديد...").build()
      val newPostAction =
        NotificationCompat.Action.Builder(
          0,
          "نشر سريع",
          actionPendingIntent(context, ACTION_NEW_POST, 4106, null, QUICK_POST_NOTIFICATION_ID, mutable = true),
        ).addRemoteInput(newPostInput).build()

      val quickPostNotif =
        NotificationCompat.Builder(context, CHANNEL_DECK)
          .setSmallIcon(R.mipmap.ic_launcher)
          .setContentTitle("bery - التحكم والتحديث والنشر")
          .setContentText("حدّث المنشورات، ارجع للسابق، أو انشر مباشرة")
          .setOngoing(true)
          .setOnlyAlertOnce(true)
          .setPriority(NotificationCompat.PRIORITY_LOW)
          .setGroup(GROUP_KEY_DECK)
          .setSortKey("1")
          .setContentIntent(openAppIntent(context, post.parentId ?: post.id))
          .addAction(prevAction)
          .addAction(refreshAction)
          .addAction(newPostAction)
          .build()

      runCatching { NotificationManagerCompat.from(context).notify(QUICK_POST_NOTIFICATION_ID, quickPostNotif) }
    } else {
      runCatching { NotificationManagerCompat.from(context).cancel(QUICK_POST_NOTIFICATION_ID) }
    }

    val friend = BeryLiveDeckStore.currentFriend()
    if (friend != null) {
      val dmInput = RemoteInput.Builder(KEY_DM_TEXT).setLabel("راسل ${friend.name}...").build()
      val sendDmAction =
        NotificationCompat.Action.Builder(
          0,
          "مراسلة",
          actionPendingIntent(
            context = context,
            action = ACTION_SEND_DM,
            requestCode = 4108,
            postId = null,
            notifId = FRIEND_CHAT_NOTIFICATION_ID,
            mutable = true,
            targetUid = friend.uid,
            targetName = friend.name,
          ),
        ).addRemoteInput(dmInput).build()

      val nextFriendAction =
        NotificationCompat.Action.Builder(
          0,
          "صديق آخر",
          actionPendingIntent(context, ACTION_NEXT_FRIEND, 4109, null, FRIEND_CHAT_NOTIFICATION_ID),
        ).build()

      val friendNotif =
        NotificationCompat.Builder(context, CHANNEL_DECK)
          .setSmallIcon(R.mipmap.ic_launcher)
          .setContentTitle("محادثة صديق: ${friend.name}")
          .setContentText(friend.lastMessage.ifBlank { "اضغط «مراسلة» لبدء الحديث" })
          .setOngoing(true)
          .setOnlyAlertOnce(true)
          .setPriority(NotificationCompat.PRIORITY_LOW)
          .setGroup(GROUP_KEY_DECK)
          .setSortKey("2")
          .setContentIntent(openAppIntent(context))
          .addAction(sendDmAction)
          .addAction(nextFriendAction)
          .build()

      runCatching { NotificationManagerCompat.from(context).notify(FRIEND_CHAT_NOTIFICATION_ID, friendNotif) }
    } else {
      runCatching { NotificationManagerCompat.from(context).cancel(FRIEND_CHAT_NOTIFICATION_ID) }
    }
  }

  fun cancelQuickDeck(context: Context) {
    runCatching {
      val manager = NotificationManagerCompat.from(context)
      manager.cancel(DECK_NOTIFICATION_ID)
      manager.cancel(QUICK_POST_NOTIFICATION_ID)
      manager.cancel(FRIEND_CHAT_NOTIFICATION_ID)
    }
  }

  fun buildBubbleServiceNotification(context: Context, stopPendingIntent: PendingIntent): Notification {
    ensureChannels(context)
    return NotificationCompat.Builder(context, CHANNEL_BUBBLE)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle("الدائرة العائمة لـ bery نشطة")
      .setContentText("اسحب داخل الدائرة لتقليب المنشورات والوسائط والدردشة فوق أي تطبيق")
      .setOngoing(true)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .setContentIntent(openAppIntent(context))
      .addAction(0, "إيقاف الدائرة", stopPendingIntent)
      .build()
  }
}
