package com.example.arqoven.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BubbleChart
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.arqoven.ui.components.ArqovenCompanyBadge
import com.example.arqoven.util.BeryShareLinks
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAmberContainer
import com.example.ui.theme.ArqAzure
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.FireCoral
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.GreentextBright
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

private const val TOTAL_PROMO_MS = 12_000L
private const val SCENE_DURATION_MS = 2_000L
private val CherryGlow = Color(0xFF2F81F7)
private val EmeraldStem = Color(0xFF10B981)
private val ArqCobalt = Color(0xFF2F81F7)

/**
 * Full-screen kinetic promotional commercial for Bery by ARQOVEN | Technology Group.
 * Highlights the twin-cherries brand, device-bound account & transfer code,
 * unified 50/50 "لك" shuffling algorithm, rich media & voice posts,
 * floating bubble + header messages/notifications, and read-only vayval.xo.je sharing.
 */
@Composable
fun BeryPromoVideoScreen(
  ctaLabel: String = "ابدأ في Bery الآن",
  onDismiss: () -> Unit,
  onTryNow: () -> Unit = onDismiss,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onDismiss)
  val context = LocalContext.current

  var isPlaying by remember { mutableStateOf(true) }
  var elapsedMs by remember { mutableLongStateOf(0L) }
  var showControls by remember { mutableStateOf(true) }

  LaunchedEffect(isPlaying) {
    val frameStep = 16L
    while (isPlaying) {
      delay(frameStep)
      elapsedMs = (elapsedMs + frameStep).coerceAtMost(TOTAL_PROMO_MS)
      if (elapsedMs >= TOTAL_PROMO_MS) {
        isPlaying = false
      }
    }
  }

  val sceneIndex = ((elapsedMs / SCENE_DURATION_MS).toInt()).coerceIn(0, 5)
  val sceneProgress =
    if (elapsedMs >= TOTAL_PROMO_MS) 1f
    else ((elapsedMs % SCENE_DURATION_MS).toFloat() / SCENE_DURATION_MS.toFloat()).coerceIn(0f, 1f)
  val totalProgress = (elapsedMs.toFloat() / TOTAL_PROMO_MS.toFloat()).coerceIn(0f, 1f)
  val finished = elapsedMs >= TOTAL_PROMO_MS

  val sharePromo: () -> Unit = {
    val shareText =
      "تعرّف على تطبيق Bery من ARQOVEN | Technology Group 🍒\n" +
        "• حساب فوري مرتبط بجهازك + رمز نقل آمن\n" +
        "• خوارزمية «لك» الذكية: 50% أولوية + 50% اكتشاف عشوائي يتجدد مع كل تحديث\n" +
        "• منشورات بالصور وتعليقات صوتية + الدائرة العائمة + مشاركة للمشاهدة فقط عبر:\n" +
        BeryShareLinks.VAYVAL_BASE_URL
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
      }
    runCatching { context.startActivity(Intent.createChooser(intent, "مشاركة إعلان Bery")) }
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(VoidBlack)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
        ) {
          showControls = !showControls
        }
        .testTag("bery_promo_video_screen"),
  ) {
    // Cohesive animated background mesh tying every scene together
    BeryPromoAmbientCanvas(sceneIndex = sceneIndex, totalProgress = totalProgress)

    // Scene transition stage
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .safeDrawingPadding()
          .padding(horizontal = 20.dp, vertical = 72.dp),
      contentAlignment = Alignment.Center,
    ) {
      AnimatedContent(
        targetState = sceneIndex,
        transitionSpec = {
          (fadeIn(tween(340, easing = FastOutSlowInEasing)) +
            slideInVertically(tween(380, easing = FastOutSlowInEasing)) { it / 7 } +
            scaleIn(tween(380, easing = FastOutSlowInEasing), initialScale = 0.94f))
            .togetherWith(
              fadeOut(tween(240)) +
                slideOutVertically(tween(240)) { -it / 10 },
            )
        },
        label = "bery_promo_scenes",
      ) { scene ->
        when (scene) {
          0 -> SceneBrandReveal(progress = sceneProgress)
          1 -> SceneDeviceAccount(progress = sceneProgress)
          2 -> SceneUnifiedAlgorithmShuffle(progress = sceneProgress)
          3 -> SceneMediaAndVoicePosts(progress = sceneProgress)
          4 -> SceneBubbleMessagesNotifications(progress = sceneProgress)
          else -> SceneShareAndOutro(
            progress = sceneProgress,
            ctaLabel = ctaLabel,
            onTryNow = onTryNow,
            onShare = sharePromo,
          )
        }
      }
    }

    // Top HUD: 6 story segments + replay/share/close
    Column(
      modifier =
        Modifier
          .align(Alignment.TopCenter)
          .fillMaxWidth()
          .safeDrawingPadding()
          .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        repeat(6) { idx ->
          val seg =
            when {
              idx < sceneIndex -> 1f
              idx == sceneIndex -> sceneProgress
              else -> 0f
            }
          LinearProgressIndicator(
            progress = { seg },
            color = if (idx == 2) EmeraldStem else CherryGlow,
            trackColor = Color.White.copy(alpha = 0.16f),
            strokeCap = StrokeCap.Round,
            modifier = Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(4.dp)),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.bery_blue_cherries_v2_1797716218114),
            contentDescription = "شعار Bery",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)),
          )
          Column {
            Text(
              text = "Bery",
              color = TextPrimary,
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 14.sp,
            )
            Text(
              text = sceneSubtitle(sceneIndex),
              color = TextSecondary,
              fontSize = 10.5.sp,
              maxLines = 1,
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { sharePromo() },
            modifier = Modifier.testTag("promo_share_button"),
          ) {
            Icon(Icons.Outlined.Share, contentDescription = "مشاركة الإعلان", tint = ArqAzureLight)
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("promo_close_button"),
          ) {
            Icon(Icons.Filled.Close, contentDescription = "إغلاق الإعلان", tint = TextPrimary)
          }
        }
      }
    }

    // Bottom playback bar
    if (showControls || finished) {
      Row(
        modifier =
          Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          color = ObsidianSurface.copy(alpha = 0.88f),
          shape = CircleShape,
          border = BorderStroke(1.dp, HairlineBorder),
          modifier = Modifier.size(48.dp),
        ) {
          IconButton(
            onClick = {
              if (finished) {
                elapsedMs = 0L
                isPlaying = true
              } else {
                isPlaying = !isPlaying
              }
            },
            modifier = Modifier.testTag("promo_play_pause_button"),
          ) {
            Icon(
              imageVector =
                when {
                  finished -> Icons.Filled.Replay
                  isPlaying -> Icons.Filled.Pause
                  else -> Icons.Filled.PlayArrow
                },
              contentDescription = if (finished) "إعادة الإعلان" else if (isPlaying) "إيقاف مؤقت" else "تشغيل",
              tint = TextPrimary,
            )
          }
        }

        // Interactive chapter jump dots
        Row(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          repeat(6) { idx ->
            val selected = idx == sceneIndex
            Surface(
              color =
                when {
                  selected -> CherryGlow
                  idx < sceneIndex -> ArqCobalt
                  else -> CharcoalElevated
                },
              shape = RoundedCornerShape(10.dp),
              modifier =
                Modifier
                  .weight(1f)
                  .height(34.dp)
                  .clickable {
                    elapsedMs = idx * SCENE_DURATION_MS + 10L
                    isPlaying = true
                  }
                  .testTag("promo_scene_dot_$idx"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = "${idx + 1}",
                  color = if (selected) Color.White else TextSecondary,
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 11.sp,
                )
              }
            }
          }
        }

        Text(
          text = "${((elapsedMs / 1000L).coerceAtMost(12L))}s/12s",
          color = TextMuted,
          fontFamily = JetBrainsMonoFamily,
          fontSize = 11.sp,
        )
      }
    }
  }
}

private fun sceneSubtitle(index: Int): String =
  when (index) {
    0 -> "Bery • ARQOVEN Technology Group"
    1 -> "حساب جهازك الفوري + رمز النقل"
    2 -> "خوارزمية «لك» الذكية 50/50"
    3 -> "منشورات وصور وتعليقات صوتية"
    4 -> "الدائرة العائمة + الرسائل والإشعارات"
    else -> "مشاركة للمشاهدة فقط • vayval.xo.je"
  }

@Composable
private fun BeryPromoAmbientCanvas(sceneIndex: Int, totalProgress: Float) {
  val inf = rememberInfiniteTransition(label = "ambient_motion")
  val drift by inf.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Reverse),
    label = "drift",
  )

  val primaryGlow =
    when (sceneIndex) {
      0, 5 -> CherryGlow
      1 -> ArqCobalt
      2 -> EmeraldStem
      3 -> FlameOrange
      else -> ArqAzureLight
    }

  Canvas(modifier = Modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(primaryGlow.copy(alpha = 0.28f), Color.Transparent),
          center = Offset(w * (0.22f + 0.56f * drift), h * (0.24f + 0.14f * sin(totalProgress * PI).toFloat())),
          radius = w * 0.72f,
        ),
      radius = w * 0.72f,
      center = Offset(w * (0.22f + 0.56f * drift), h * (0.24f + 0.14f * sin(totalProgress * PI).toFloat())),
    )
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(ArqCobalt.copy(alpha = 0.22f), Color.Transparent),
          center = Offset(w * (0.82f - 0.4f * drift), h * 0.76f),
          radius = w * 0.68f,
        ),
      radius = w * 0.68f,
      center = Offset(w * (0.82f - 0.4f * drift), h * 0.76f),
    )
  }
}

// ---------------------------------------------------------------------------
// Scene 0: Brand Reveal — Twin Cherries Bery + ARQOVEN | Technology Group
// ---------------------------------------------------------------------------
@Composable
private fun SceneBrandReveal(progress: Float) {
  val logoScale by animateFloatAsState(
    targetValue = if (progress > 0.05f) 1f else 0.76f,
    animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
    label = "logo_scale",
  )

  Column(
    modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Surface(
        color = CherryGlow.copy(alpha = 0.18f),
        shape = CircleShape,
        modifier = Modifier.size(164.dp).scale(1f + 0.08f * sin(progress * PI * 2).toFloat()),
      ) {}
      Image(
        painter = painterResource(id = R.drawable.bery_blue_cherries_v2_1797716218114),
        contentDescription = "شعار Bery الكرزتين",
        contentScale = ContentScale.Crop,
        modifier =
          Modifier
            .size(126.dp)
            .scale(logoScale)
            .clip(RoundedCornerShape(32.dp)),
      )
    }

    Text(
      text = "Bery",
      style =
        TextStyle(
          brush = Brush.linearGradient(listOf(CherryGlow, Color(0xFF38BDF8), EmeraldStem)),
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 48.sp,
          letterSpacing = 2.sp,
        ),
    )

    Text(
      text = "منصة منشوراتك الذكية بعالم مترابط يتحرك معك",
      color = TextPrimary,
      fontSize = 17.sp,
      fontWeight = FontWeight.Bold,
      textAlign = TextAlign.Center,
      lineHeight = 25.sp,
    )

    Text(
      text = "هوية فورية لجهازك • خوارزمية «لك» متجددة • وسائط وصوت • مشاركة فورية",
      color = TextSecondary,
      fontSize = 12.5.sp,
      textAlign = TextAlign.Center,
      lineHeight = 19.sp,
    )

    Spacer(modifier = Modifier.height(6.dp))
    ArqovenCompanyBadge(compact = false)
  }
}

// ---------------------------------------------------------------------------
// Scene 1: Device-Bound Account & Random Transfer Code
// ---------------------------------------------------------------------------
@Composable
private fun SceneDeviceAccount(progress: Float) {
  val codeRevealed = progress > 0.35f
  val confirmed = progress > 0.68f

  Column(
    modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    ScenePill(icon = Icons.Outlined.PhoneAndroid, text = "حساب فوري مرتبط بجهازك", tint = ArqCobalt)

    Text(
      text = "ادخل فوراً باسمك و @username فريد",
      color = TextPrimary,
      fontSize = 23.sp,
      fontWeight = FontWeight.ExtraBold,
      textAlign = TextAlign.Center,
    )

    Surface(
      color = CharcoalElevated,
      shape = RoundedCornerShape(20.dp),
      border = BorderStroke(1.dp, ArqCobalt.copy(alpha = 0.55f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Image(
            painter = painterResource(id = R.drawable.bery_blue_cherries_v2_1797716218114),
            contentDescription = null,
            modifier = Modifier.size(44.dp).clip(CircleShape),
            contentScale = ContentScale.Crop,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text("سالم أحمد (الاسم متاح للجميع)", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text("@salem_b29  •  مرتبط بهذا الجهاز", color = ArqAzureLight, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp)
          }
          Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = EmeraldStem, modifier = Modifier.size(22.dp))
        }

        Surface(
          color = ObsidianSurface,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, if (confirmed) EmeraldStem else HairlineBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Outlined.Key, contentDescription = null, tint = ArqAmber, modifier = Modifier.size(18.dp))
              Text(
                text = if (codeRevealed) "BRY-8K4M-29XQ" else "BRY-••••-••••",
                color = ArqAzureLight,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
              )
            }
            Surface(
              color = if (confirmed) EmeraldStem.copy(alpha = 0.2f) else ArqAmberContainer,
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = if (confirmed) "تم التأكيد ✓" else "رمز نقل عشوائي",
                color = if (confirmed) EmeraldStem else ArqAzureLight,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }

        Text(
          text = "يبقى حسابك على جهازك حتى بعد حذف التطبيق وإعادته، ولا ينتقل لجهاز آخر إلا برمز النقل وتأكيدك.",
          color = TextSecondary,
          fontSize = 12.sp,
          lineHeight = 18.sp,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

// ---------------------------------------------------------------------------
// Scene 2: Unified "لك" Algorithm — 50% Priority / 50% Random + Live Shuffle
// ---------------------------------------------------------------------------
@Composable
private fun SceneUnifiedAlgorithmShuffle(progress: Float) {
  val shufflePhase = (progress * 3f).toInt().coerceIn(0, 2)
  val barFill by animateFloatAsState(
    targetValue = if (progress > 0.08f) 0.5f else 0.05f,
    animationSpec = tween(700, easing = FastOutSlowInEasing),
    label = "algo_fill",
  )

  val deck =
    remember(shufflePhase) {
      when (shufflePhase) {
        0 ->
          listOf(
            PromoMiniCard("مؤيَّد • @noura", "تصميم معماري مذهل من القاهرة ✨", CherryGlow, "أولوية المؤيَّدين"),
            PromoMiniCard("اقتراح عشوائي • JP", "قهوة الفجر في شوارع طوكيو الهادئة", EmeraldStem, "اكتشاف 50%"),
            PromoMiniCard("مشاهدة طويلة • @omar", "تحليل سريع لتطور شاشات OLED", ArqCobalt, "تفاعل مستمر"),
          )
        1 ->
          listOf(
            PromoMiniCard("اقتراح عشوائي • DE", "ملاحظة صوتية من استوديو برلين 🎙", EmeraldStem, "تبديل تلقائي"),
            PromoMiniCard("الدائرة • @hana", "صور ليلية للمجرة من مرصد الصحراء", CherryGlow, "أقرب الأصدقاء"),
            PromoMiniCard("اقتراح عشوائي • BR", "لقطة شارع بعد المطر في ساو باولو", ArqAmber, "اكتشاف 50%"),
          )
        else ->
          listOf(
            PromoMiniCard("مشاهدة طويلة • @tariq", "خريطة تفاعلية لأفضل الوجهات الهادئة", ArqCobalt, "تحديث جديد"),
            PromoMiniCard("مؤيَّد • @layla", "أحدث رسوماتي الرقمية لهذا الأسبوع", CherryGlow, "أولوية المؤيَّدين"),
            PromoMiniCard("اقتراح عشوائي • MA", "موسيقى كلاسيكية وتجارب بصرية", EmeraldStem, "اكتشاف 50%"),
          )
      }
    }

  Column(
    modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
      ScenePill(icon = Icons.Outlined.AutoAwesome, text = "لك (موحد)", tint = CherryGlow)
      ScenePill(icon = Icons.Outlined.Refresh, text = "تبديل مع كل تحديث", tint = EmeraldStem)
    }

    Text(
      text = "خوارزمية واحدة تخلط 50% أولويتك و 50% اكتشاف عشوائي",
      color = TextPrimary,
      fontSize = 20.sp,
      fontWeight = FontWeight.ExtraBold,
      textAlign = TextAlign.Center,
      lineHeight = 28.sp,
    )

    // Animated 50/50 split bar
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(10.dp)).background(ObsidianSurface),
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxHeight()
              .fillMaxWidth(barFill)
              .background(Brush.horizontalGradient(listOf(CherryGlow, ArqCobalt))),
        )
        Box(
          modifier =
            Modifier
              .fillMaxHeight()
              .weight(1f)
              .background(Brush.horizontalGradient(listOf(EmeraldStem, Color(0xFF06B6D4)))),
        )
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Icon(Icons.Outlined.Timer, null, tint = CherryGlow, modifier = Modifier.size(14.dp))
          Text("50% مؤيَّدون + تفاعل + مشاهدة طويلة", color = TextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Icon(Icons.Outlined.Shuffle, null, tint = EmeraldStem, modifier = Modifier.size(14.dp))
          Text("50% اقتراحات عشوائية", color = EmeraldStem, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
        }
      }
    }

    // Animated shuffling mini post cards
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      deck.forEachIndexed { idx, card ->
        val wave = sin((progress * PI * 2.5 + idx).toDouble()).toFloat() * 10f
        Surface(
          color = CharcoalElevated,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, card.accent.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth().offset { IntOffset(wave.roundToInt(), 0) },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(card.author, color = GreentextBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
              Text(card.text, color = TextPrimary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Surface(color = card.accent.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
              Text(
                text = card.badge,
                color = card.accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              )
            }
          }
        }
      }
    }
  }
}

private data class PromoMiniCard(
  val author: String,
  val text: String,
  val accent: Color,
  val badge: String,
)

// ---------------------------------------------------------------------------
// Scene 3: Rich Media Posts, Voice Comments & Profile Media
// ---------------------------------------------------------------------------
@Composable
private fun SceneMediaAndVoicePosts(progress: Float) {
  val flamePop by animateFloatAsState(
    targetValue = if (progress > 0.3f) 1.15f else 0.9f,
    animationSpec = spring(dampingRatio = 0.45f),
    label = "flame_pop",
  )

  Column(
    modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    ScenePill(icon = Icons.Filled.GraphicEq, text = "صور + تعليقات صوتية + وسائط حسابك", tint = FlameOrange)

    Text(
      text = "منشورات غنية وتظهر بوسائطها في كل مكان",
      color = TextPrimary,
      fontSize = 21.sp,
      fontWeight = FontWeight.ExtraBold,
      textAlign = TextAlign.Center,
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Surface(
        color = CharcoalElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.weight(1f),
      ) {
        Column {
          Image(
            painter = painterResource(id = R.drawable.img_post_architecture_1797612725814),
            contentDescription = "صورة منشور معماري",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(112.dp),
          )
          Text(
            text = "منشور بصورة • في «حسابي»",
            color = TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(8.dp),
          )
        }
      }
      Surface(
        color = CharcoalElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.weight(1f),
      ) {
        Column {
          Image(
            painter = painterResource(id = R.drawable.img_post_astronomy_1797612724142),
            contentDescription = "صورة منشور فلكي",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(112.dp),
          )
          Text(
            text = "تحديث فوري لكل دولة",
            color = TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(8.dp),
          )
        }
      }
    }

    Surface(
      color = ObsidianSurface,
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.dp, CherryGlow.copy(alpha = 0.4f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = ArqAzureLight, modifier = Modifier.size(22.dp))
        Row(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(3.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          repeat(18) { i ->
            val amp = (8f + 16f * kotlin.math.abs(sin((progress * 9f + i * 0.6f).toDouble()).toFloat()))
            Box(
              modifier =
                Modifier
                  .width(3.dp)
                  .height(amp.dp)
                  .clip(RoundedCornerShape(3.dp))
                  .background(if (i % 2 == 0) CherryGlow else ArqAzureLight),
            )
          }
        }
        Row(
          modifier = Modifier.scale(flamePop),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = FlameOrange, modifier = Modifier.size(20.dp))
          Text("128", color = FlameOrange, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
      }
    }
  }
}

// ---------------------------------------------------------------------------
// Scene 4: Floating Circle Bubble + Top-Header Messages & Notifications
// ---------------------------------------------------------------------------
@Composable
private fun SceneBubbleMessagesNotifications(progress: Float) {
  val bobY = (sin(progress * PI * 2.0) * 10.0).toFloat().roundToInt()

  Column(
    modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    ScenePill(icon = Icons.Outlined.BubbleChart, text = "الدائرة العائمة + رسائل سريعة", tint = ArqAzureLight)

    Text(
      text = "تصفح عشوائي وراسل من الأعلى أو داخل الدائرة",
      color = TextPrimary,
      fontSize = 20.sp,
      fontWeight = FontWeight.ExtraBold,
      textAlign = TextAlign.Center,
      lineHeight = 28.sp,
    )

    // Mock compact header showing Messages & Notifications beside Refresh
    Surface(
      color = ObsidianSurface,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, HairlineBorder),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Bery", color = CherryGlow, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
          HeaderBadgeMock(Icons.AutoMirrored.Outlined.Chat, ArqAzureLight, false)
          HeaderBadgeMock(Icons.Outlined.NotificationsActive, FireCoral, true)
          HeaderBadgeMock(Icons.Outlined.Refresh, EmeraldStem, false)
        }
      }
    }

    // Floating Cherry Bubble card
    Surface(
      color = CharcoalElevated,
      shape = RoundedCornerShape(22.dp),
      border = BorderStroke(1.5.dp, CherryGlow.copy(alpha = 0.65f)),
      modifier = Modifier.fillMaxWidth().offset { IntOffset(0, bobY) },
    ) {
      Row(
        modifier = Modifier.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.bery_blue_cherries_v2_1797716218114),
          contentDescription = "الدائرة العائمة",
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(54.dp).clip(CircleShape),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("الدائرة العائمة • عرض عشوائي", color = ArqAzureLight, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
          Text(
            "اقلب المنشورات، أرسل الرسائل، وردّ فوراً من فوق أي تطبيق أو من شريط الإشعارات.",
            color = TextSecondary,
            fontSize = 12.sp,
            lineHeight = 18.sp,
          )
        }
      }
    }

    Text(
      text = "شريط سفلي نظيف: «الرئيسية» و«حسابي» فقط",
      color = TextMuted,
      fontSize = 12.sp,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
private fun HeaderBadgeMock(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, dot: Boolean) {
  Box(contentAlignment = Alignment.TopEnd) {
    Surface(color = CharcoalElevated, shape = CircleShape, modifier = Modifier.size(38.dp)) {
      Box(contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
      }
    }
    if (dot) {
      Box(
        modifier =
          Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(CherryGlow),
      )
    }
  }
}

// ---------------------------------------------------------------------------
// Scene 5: Read-Only Share Link vayval.xo.je + Brand Outro CTA
// ---------------------------------------------------------------------------
@Composable
private fun SceneShareAndOutro(
  progress: Float,
  ctaLabel: String,
  onTryNow: () -> Unit,
  onShare: () -> Unit,
) {
  val alpha by animateFloatAsState(targetValue = (0.65f + 0.35f * progress).coerceIn(0f, 1f), label = "cta_alpha")

  Column(
    modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Image(
      painter = painterResource(id = R.drawable.bery_blue_cherries_v2_1797716218114),
      contentDescription = "شعار Bery",
      contentScale = ContentScale.Crop,
      modifier = Modifier.size(88.dp).clip(RoundedCornerShape(24.dp)),
    )

    Text(
      text = "شارك أي منشور أو حساب للمشاهدة فقط",
      color = TextPrimary,
      fontSize = 20.sp,
      fontWeight = FontWeight.ExtraBold,
      textAlign = TextAlign.Center,
    )

    Surface(
      color = ObsidianSurface,
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, ArqCobalt.copy(alpha = 0.5f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Outlined.Link, contentDescription = null, tint = ArqAzureLight, modifier = Modifier.size(18.dp))
        Text(
          text = "vayval.xo.je",
          color = ArqAzureLight,
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp,
        )
        Surface(color = CherryGlow.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
          Text(
            text = "مشاهدة فقط",
            color = CherryGlow,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }
    }

    Button(
      onClick = onTryNow,
      colors = ButtonDefaults.buttonColors(containerColor = CherryGlow, contentColor = Color.White),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().height(52.dp).alpha(alpha).testTag("promo_cta_try_now"),
    ) {
      Text(ctaLabel, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
    }

    OutlinedButton(
      onClick = onShare,
      border = BorderStroke(1.dp, ArqAzureLight.copy(alpha = 0.5f)),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("promo_outro_share_button"),
    ) {
      Icon(Icons.Outlined.Share, contentDescription = null, tint = ArqAzureLight, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text("مشاركة إعلان Bery", color = ArqAzureLight, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }

    Spacer(modifier = Modifier.height(2.dp))
    ArqovenCompanyBadge(compact = true)
  }
}

@Composable
private fun ScenePill(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  text: String,
  tint: Color,
) {
  Surface(
    color = tint.copy(alpha = 0.14f),
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
      Text(text, color = tint, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
  }
}
