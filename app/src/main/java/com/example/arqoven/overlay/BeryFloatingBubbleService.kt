package com.example.arqoven.overlay

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.example.MainActivity
import com.example.R
import com.example.arqoven.data.ArqRepository
import com.example.arqoven.notifications.BeryLiveDeckStore
import com.example.arqoven.notifications.BeryNotificationHelper
import com.example.arqoven.util.ArqMediaHelper
import com.example.arqoven.util.ArqTextUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Upgraded floating bubble overlay with sleek bery v3 emblem, pure-black cobalt styling,
 * horizontal swipe-to-flip posts, live post refresh, media display, and direct friend chat mode.
 */
class BeryFloatingBubbleService : Service() {

  companion object {
    const val ACTION_STOP = "com.example.bery.BUBBLE_STOP"
    @Volatile var isRunning: Boolean = false
      private set

    fun start(context: Context): Boolean {
      if (!Settings.canDrawOverlays(context)) return false
      val intent = Intent(context, BeryFloatingBubbleService::class.java)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
      return true
    }

    fun stop(context: Context) {
      context.stopService(Intent(context, BeryFloatingBubbleService::class.java))
    }
  }

  private enum class BubbleMode { COMMENT, NEW_POST, CHAT_FRIEND }

  private lateinit var windowManager: WindowManager
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

  private var bubbleView: View? = null
  private var panelView: View? = null
  private var swipeCard: LinearLayout? = null
  private var bubbleParams: WindowManager.LayoutParams? = null
  private var panelParams: WindowManager.LayoutParams? = null
  private var isExpanded = false
  private var currentMode = BubbleMode.COMMENT

  // Panel widgets
  private var tvHeader: TextView? = null
  private var tvSwipeHint: TextView? = null
  private var tvAuthor: TextView? = null
  private var tvSubject: TextView? = null
  private var tvContent: TextView? = null
  private var ivMedia: ImageView? = null
  private var tvAudioBadge: TextView? = null
  private var btnLike: Button? = null
  private var etInput: EditText? = null
  private var btnSend: Button? = null
  private var btnModeToggle: Button? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    isRunning = true

    val stopIntent =
      Intent(this, BeryFloatingBubbleService::class.java).apply { action = ACTION_STOP }
    val stopPending =
      PendingIntent.getService(
        this,
        7701,
        stopIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val notif = BeryNotificationHelper.buildBubbleServiceNotification(this, stopPending)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(
        BeryNotificationHelper.BUBBLE_NOTIFICATION_ID,
        notif,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
      )
    } else {
      startForeground(BeryNotificationHelper.BUBBLE_NOTIFICATION_ID, notif)
    }

    if (!Settings.canDrawOverlays(this)) {
      stopSelf()
      return
    }

    createBubbleOverlay()
    createReaderPanel()

    serviceScope.launch {
      BeryLiveDeckStore.posts.collectLatest { refreshPanelContent() }
    }
    serviceScope.launch {
      BeryLiveDeckStore.currentIndex.collectLatest { refreshPanelContent() }
    }
    serviceScope.launch {
      BeryLiveDeckStore.friends.collectLatest { refreshPanelContent() }
    }
    serviceScope.launch {
      BeryLiveDeckStore.friendIndex.collectLatest { refreshPanelContent() }
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP) {
      stopSelf()
      return START_NOT_STICKY
    }
    return START_STICKY
  }

  private fun dp(value: Int): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

  private fun overlayType(): Int =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    } else {
      @Suppress("DEPRECATION")
      WindowManager.LayoutParams.TYPE_PHONE
    }

  @SuppressLint("ClickableViewAccessibility")
  private fun createBubbleOverlay() {
    val size = dp(58)
    val container =
      FrameLayout(this).apply {
        background =
          GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.BLACK)
            setStroke(dp(2), Color.parseColor("#2F81F7"))
          }
        elevation = dp(8).toFloat()
      }
    val logo =
      ImageView(this).apply {
        setImageResource(R.drawable.bery_three_feathers_logo_1797627476454)
        scaleType = ImageView.ScaleType.CENTER_CROP
        setPadding(dp(7), dp(7), dp(7), dp(7))
      }
    container.addView(logo, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

    val params =
      WindowManager.LayoutParams(
        size,
        size,
        overlayType(),
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = dp(16)
        y = dp(180)
      }

    var startX = 0
    var startY = 0
    var touchX = 0f
    var touchY = 0f
    var moved = false

    container.setOnTouchListener { _, event ->
      when (event.action) {
        MotionEvent.ACTION_DOWN -> {
          startX = params.x
          startY = params.y
          touchX = event.rawX
          touchY = event.rawY
          moved = false
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = (event.rawX - touchX).toInt()
          val dy = (event.rawY - touchY).toInt()
          if (abs(dx) > 8 || abs(dy) > 8) moved = true
          params.x = startX + dx
          params.y = startY + dy
          runCatching { windowManager.updateViewLayout(container, params) }
          true
        }
        MotionEvent.ACTION_UP -> {
          if (!moved) togglePanel()
          true
        }
        else -> false
      }
    }

    bubbleView = container
    bubbleParams = params
    runCatching { windowManager.addView(container, params) }
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun createReaderPanel() {
    val root =
      LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        setPadding(dp(14), dp(12), dp(14), dp(14))
        background =
          GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(18).toFloat()
            setColor(Color.parseColor("#F5090C10"))
            setStroke(dp(1), Color.parseColor("#1F2836"))
          }
      }

    // Header bar
    val headerRow = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
    }
    tvHeader = TextView(this).apply {
      text = "bery"
      setTextColor(Color.parseColor("#58A6FF"))
      textSize = 14f
      setTypeface(typeface, Typeface.BOLD)
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }
    val btnRefresh = makeTextBtn("تحديث", "#7DD3FC") {
      BeryLiveDeckStore.triggerRefresh()
      refreshPanelContent()
      Toast.makeText(this, "تم تحديث المنشورات", Toast.LENGTH_SHORT).show()
    }
    val btnOpenApp = makeTextBtn("فتح", "#2F81F7") {
      val launch = Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
      }
      startActivity(launch)
      collapsePanel()
    }
    val btnStop = makeTextBtn("إيقاف", "#EF5350") { stopSelf() }
    val btnCollapse = makeTextBtn("إغلاق", "#94A3B8") { collapsePanel() }
    headerRow.addView(tvHeader)
    headerRow.addView(btnRefresh)
    headerRow.addView(btnOpenApp)
    headerRow.addView(btnStop)
    headerRow.addView(btnCollapse)
    root.addView(headerRow)

    tvSwipeHint = TextView(this).apply {
      text = "اسحب يميناً أو يساراً للتقليب"
      setTextColor(Color.parseColor("#64748B"))
      textSize = 11f
      gravity = Gravity.CENTER
      setPadding(0, dp(2), 0, dp(6))
    }
    root.addView(tvSwipeHint)

    // Swipeable post/chat card container
    val card =
      LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(10), dp(8), dp(10), dp(8))
        background =
          GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(12).toFloat()
            setColor(Color.parseColor("#10151D"))
          }
      }
    swipeCard = card

    val scroll = ScrollView(this).apply {
      layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(215))
    }
    val postCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    tvAuthor = TextView(this).apply {
      setTextColor(Color.parseColor("#56C271"))
      textSize = 13f
      setTypeface(typeface, Typeface.BOLD)
    }
    tvSubject = TextView(this).apply {
      setTextColor(Color.parseColor("#58A6FF"))
      textSize = 13f
      setTypeface(typeface, Typeface.BOLD)
      maxLines = 2
      ellipsize = TextUtils.TruncateAt.END
      setPadding(0, dp(2), 0, 0)
    }
    tvContent = TextView(this).apply {
      setTextColor(Color.parseColor("#E6EDF3"))
      textSize = 13f
      setPadding(0, dp(4), 0, dp(6))
    }
    ivMedia = ImageView(this).apply {
      scaleType = ImageView.ScaleType.CENTER_CROP
      visibility = View.GONE
      layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(115)).apply {
        topMargin = dp(4)
        bottomMargin = dp(4)
      }
    }
    tvAudioBadge = TextView(this).apply {
      text = "يتضمن مقطعاً صوتياً - افتح التطبيق للاستماع"
      setTextColor(Color.parseColor("#7DD3FC"))
      textSize = 11f
      visibility = View.GONE
      setPadding(0, dp(2), 0, dp(4))
    }

    postCol.addView(tvAuthor)
    postCol.addView(tvSubject)
    postCol.addView(ivMedia)
    postCol.addView(tvAudioBadge)
    postCol.addView(tvContent)
    scroll.addView(postCol)
    card.addView(scroll)

    // Horizontal swipe listener to flip between posts or friends smoothly
    var downX = 0f
    var downY = 0f
    var swiping = false
    val swipeListener = View.OnTouchListener { _, event ->
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          downX = event.rawX
          downY = event.rawY
          swiping = false
          false
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = event.rawX - downX
          val dy = event.rawY - downY
          if (abs(dx) > dp(16) && abs(dx) > abs(dy) * 1.2f) {
            swiping = true
            card.translationX = dx * 0.45f
            card.alpha = (1f - (abs(dx) / dp(260).toFloat())).coerceIn(0.45f, 1f)
            true
          } else {
            false
          }
        }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
          val dx = event.rawX - downX
          if (swiping && abs(dx) > dp(52)) {
            val goNext = dx < 0
            val outX = if (goNext) -dp(120).toFloat() else dp(120).toFloat()
            card.animate().translationX(outX).alpha(0f).setDuration(120L).withEndAction {
              if (currentMode == BubbleMode.CHAT_FRIEND) {
                BeryLiveDeckStore.moveNextFriend()
              } else {
                if (goNext) BeryLiveDeckStore.moveNext() else BeryLiveDeckStore.movePrev()
              }
              refreshPanelContent()
              card.translationX = -outX * 0.6f
              card.animate().translationX(0f).alpha(1f).setDuration(160L).start()
            }.start()
            true
          } else {
            card.animate().translationX(0f).alpha(1f).setDuration(120L).start()
            swiping
          }
        }
        else -> false
      }
    }
    card.setOnTouchListener(swipeListener)
    scroll.setOnTouchListener(swipeListener)
    root.addView(card)

    // Action row: Flame / Switch Friend | 3-way Mode Cycle
    val actions = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      setPadding(0, dp(8), 0, dp(6))
    }
    btnLike = makeActionBtn("إشعال (0)", "#161D28", "#E6EDF3") {
      if (currentMode == BubbleMode.CHAT_FRIEND) {
        BeryLiveDeckStore.moveNextFriend()
        refreshPanelContent()
      } else {
        handleLikeCurrent()
      }
    }
    btnModeToggle = makeActionBtn("نشر جديد", "#0C2240", "#58A6FF") {
      currentMode =
        when (currentMode) {
          BubbleMode.COMMENT -> BubbleMode.NEW_POST
          BubbleMode.NEW_POST -> BubbleMode.CHAT_FRIEND
          BubbleMode.CHAT_FRIEND -> BubbleMode.COMMENT
        }
      updateInputModeUi()
      refreshPanelContent()
    }
    actions.addView(btnLike, LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginEnd = dp(6) })
    actions.addView(btnModeToggle, LinearLayout.LayoutParams(0, dp(42), 1f))
    root.addView(actions)

    // Inline comment / new post / friend DM input
    val inputRow = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
    }
    etInput = EditText(this).apply {
      hint = "اكتب تعليقاً سريعاً..."
      setHintTextColor(Color.parseColor("#64748B"))
      setTextColor(Color.WHITE)
      textSize = 13f
      maxLines = 3
      setPadding(dp(10), dp(8), dp(10), dp(8))
      background =
        GradientDrawable().apply {
          shape = GradientDrawable.RECTANGLE
          cornerRadius = dp(10).toFloat()
          setColor(Color.parseColor("#000000"))
          setStroke(dp(1), Color.parseColor("#1F2836"))
        }
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
        marginEnd = dp(6)
      }
    }
    btnSend = makeActionBtn("إرسال", "#2F81F7", "#FFFFFF") { handleSendInput() }
    inputRow.addView(etInput)
    inputRow.addView(btnSend, LinearLayout.LayoutParams(dp(72), dp(42)))
    root.addView(inputRow)

    @Suppress("DEPRECATION")
    val softMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
    val params =
      WindowManager.LayoutParams(
        dp(324),
        WindowManager.LayoutParams.WRAP_CONTENT,
        overlayType(),
        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.CENTER
        softInputMode = softMode
      }

    panelView = root
    panelParams = params
    updateInputModeUi()
    refreshPanelContent()
  }

  private fun makeTextBtn(label: String, colorHex: String, onClick: () -> Unit): TextView =
    TextView(this).apply {
      text = label
      setTextColor(Color.parseColor(colorHex))
      textSize = 12f
      setTypeface(typeface, Typeface.BOLD)
      setPadding(dp(8), dp(8), dp(6), dp(8))
      setOnClickListener { onClick() }
    }

  private fun makeActionBtn(label: String, bgHex: String, fgHex: String, onClick: () -> Unit): Button =
    Button(this).apply {
      text = label
      isAllCaps = false
      textSize = 12f
      setTypeface(typeface, Typeface.BOLD)
      setTextColor(Color.parseColor(fgHex))
      background =
        GradientDrawable().apply {
          shape = GradientDrawable.RECTANGLE
          cornerRadius = dp(10).toFloat()
          setColor(Color.parseColor(bgHex))
        }
      setPadding(dp(8), 0, dp(8), 0)
      setOnClickListener { onClick() }
    }

  private fun updateInputModeUi() {
    when (currentMode) {
      BubbleMode.COMMENT -> {
        etInput?.hint = "اكتب تعليقاً سريعاً..."
        btnModeToggle?.text = "نشر جديد"
        btnSend?.text = "إرسال"
        tvSwipeHint?.text = "اسحب يميناً أو يساراً لتقليب المنشورات"
      }
      BubbleMode.NEW_POST -> {
        etInput?.hint = "اكتب منشوراً جديداً..."
        btnModeToggle?.text = "محادثة صديق"
        btnSend?.text = "نشر"
        tvSwipeHint?.text = "اسحب يميناً أو يساراً لتقليب المنشورات"
      }
      BubbleMode.CHAT_FRIEND -> {
        etInput?.hint = "اكتب رسالة لصديقك..."
        btnModeToggle?.text = "العودة للمنشورات"
        btnSend?.text = "إرسال"
        tvSwipeHint?.text = "اسحب للتنقل بين الأصدقاء ومراسلتهم مباشرة"
      }
    }
  }

  private fun refreshPanelContent() {
    if (currentMode == BubbleMode.CHAT_FRIEND) {
      val friends = BeryLiveDeckStore.friends.value
      val friend = BeryLiveDeckStore.currentFriend()
      val fIdx = BeryLiveDeckStore.friendIndex.value
      ivMedia?.visibility = View.GONE
      tvAudioBadge?.visibility = View.GONE
      if (friend == null) {
        tvHeader?.text = "الدردشة السريعة"
        tvAuthor?.text = ""
        tvSubject?.text = "لا توجد محادثات أصدقاء حالياً"
        tvContent?.text = "تواصل مع أحد الأعضاء داخل التطبيق لتظهر محادثته هنا."
        btnLike?.text = "تحديث"
      } else {
        tvHeader?.text = "صديق (${fIdx + 1}/${friends.size})"
        tvAuthor?.text = friend.name
        tvSubject?.text = "آخر رسالة"
        tvSubject?.visibility = View.VISIBLE
        tvContent?.text = friend.lastMessage.ifBlank { "ابدأ الحديث الآن..." }
        btnLike?.text = "صديق آخر"
        btnLike?.setTextColor(Color.parseColor("#7DD3FC"))
      }
      return
    }

    val list = BeryLiveDeckStore.posts.value
    val post = BeryLiveDeckStore.currentPost()
    val idx = BeryLiveDeckStore.currentIndex.value
    if (post == null) {
      tvHeader?.text = "bery"
      tvAuthor?.text = ""
      tvSubject?.text = "لا توجد منشورات بعد"
      tvContent?.text = "استخدم «نشر جديد» لإضافة أول منشور."
      ivMedia?.visibility = View.GONE
      tvAudioBadge?.visibility = View.GONE
      btnLike?.text = "إشعال"
      return
    }
    tvHeader?.text = "bery (${idx + 1}/${list.size})"
    tvAuthor?.text = "${post.authorName}  •  ${ArqTextUtils.formatRelativeTimeArabic(post.createdAtMillis)}"
    tvSubject?.text = post.subject
    tvSubject?.visibility = if (post.subject.isNotBlank()) View.VISIBLE else View.GONE
    tvContent?.text = post.content.ifBlank { "منشور يحتوي على وسائط" }

    val imgMedia = post.media.firstOrNull { it.type == "image" && it.url.isNotBlank() }
    val bmp = imgMedia?.let { ArqMediaHelper.resolvePreviewBitmap(this, it.url, maxDimension = 640) }
    if (bmp != null) {
      ivMedia?.setImageBitmap(bmp)
      ivMedia?.visibility = View.VISIBLE
    } else {
      ivMedia?.visibility = View.GONE
    }
    tvAudioBadge?.visibility = if (post.media.any { it.type == "audio" }) View.VISIBLE else View.GONE

    btnLike?.text =
      if (post.isReactedByMe) "مشتعل (${post.reactionsCount})"
      else "إشعال (${post.reactionsCount})"
    btnLike?.setTextColor(Color.parseColor(if (post.isReactedByMe) "#FF5A1F" else "#E6EDF3"))
  }

  private fun handleLikeCurrent() {
    val post = BeryLiveDeckStore.currentPost() ?: return
    if (post.isSeedPost) {
      BeryLiveDeckStore.markReactionLocally(post.id, !post.isReactedByMe)
      refreshPanelContent()
      return
    }
    val user = Firebase.auth.currentUser ?: return
    val db = FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
    val repo = ArqRepository(db, user.uid, user.email, user.displayName)
    val myName = BeryLiveDeckStore.myProfile.value?.displayName ?: user.displayName ?: "عضو"
    serviceScope.launch(Dispatchers.IO) {
      repo.toggleReaction(post, myName).onSuccess { nowReacted ->
        BeryLiveDeckStore.markReactionLocally(post.id, nowReacted)
        launch(Dispatchers.Main) { refreshPanelContent() }
      }
    }
  }

  private fun handleSendInput() {
    val text = etInput?.text?.toString()?.trim().orEmpty()
    if (text.isEmpty()) return
    val user = Firebase.auth.currentUser
    val profile = BeryLiveDeckStore.myProfile.value
    if (user == null || profile == null) {
      Toast.makeText(this, "سجّل الدخول داخل bery أولاً", Toast.LENGTH_SHORT).show()
      return
    }
    val db = FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
    val repo = ArqRepository(db, user.uid, user.email, user.displayName)

    if (currentMode == BubbleMode.CHAT_FRIEND) {
      val friend = BeryLiveDeckStore.currentFriend()
      if (friend == null) {
        Toast.makeText(this, "اختر صديقاً للمراسلة", Toast.LENGTH_SHORT).show()
        return
      }
      serviceScope.launch(Dispatchers.IO) {
        repo.sendDirectMessage(friend.uid, friend.name, profile.displayName, text)
          .onSuccess {
            BeryLiveDeckStore.appendFriendLastMessageLocally(friend.uid, text)
            launch(Dispatchers.Main) {
              etInput?.setText("")
              refreshPanelContent()
              Toast.makeText(this@BeryFloatingBubbleService, "تم الإرسال إلى ${friend.name}", Toast.LENGTH_SHORT).show()
            }
          }
          .onFailure {
            launch(Dispatchers.Main) {
              Toast.makeText(this@BeryFloatingBubbleService, "تعذر إرسال الرسالة", Toast.LENGTH_SHORT).show()
            }
          }
      }
      return
    }

    val post = BeryLiveDeckStore.currentPost()
    serviceScope.launch(Dispatchers.IO) {
      val result =
        if (currentMode == BubbleMode.NEW_POST || post == null) {
          repo.createPost(profile, "", text, emptyList(), null, null)
        } else {
          repo.createReply(profile, post, null, text, emptyList())
        }
      launch(Dispatchers.Main) {
        result.onSuccess {
          etInput?.setText("")
          Toast.makeText(
            this@BeryFloatingBubbleService,
            if (currentMode == BubbleMode.NEW_POST || post == null) "تم نشر منشورك" else "تم إرسال التعليق",
            Toast.LENGTH_SHORT,
          ).show()
        }.onFailure {
          Toast.makeText(this@BeryFloatingBubbleService, "تعذر الإرسال، حاول مجدداً", Toast.LENGTH_SHORT).show()
        }
      }
    }
  }

  private fun togglePanel() {
    if (isExpanded) collapsePanel() else expandPanel()
  }

  private fun expandPanel() {
    val panel = panelView ?: return
    val params = panelParams ?: return
    if (!isExpanded) {
      refreshPanelContent()
      runCatching { windowManager.addView(panel, params) }
      isExpanded = true
    }
  }

  private fun collapsePanel() {
    val panel = panelView ?: return
    if (isExpanded) {
      runCatching { windowManager.removeView(panel) }
      isExpanded = false
    }
  }

  override fun onDestroy() {
    isRunning = false
    collapsePanel()
    bubbleView?.let { runCatching { windowManager.removeView(it) } }
    serviceScope.cancel()
    super.onDestroy()
  }
}
