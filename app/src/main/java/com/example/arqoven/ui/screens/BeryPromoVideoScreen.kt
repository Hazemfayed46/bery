package com.example.arqoven.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.BubbleChart
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAmberContainer
import com.example.ui.theme.ArqAzure
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.GreentextLime
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

private const val TOTAL_PROMO_MS = 10_000L
private const val SCENE_DURATION_MS = 2_000L
private const val BERY_INVITE_URL =
  "https://ais-pre-flqiqivizd4ppros7estwg-1048168244493.europe-west2.run.app"

/**
 * Full-screen 60fps animated promotional commercial reel for bery.
 * Tapping anywhere toggles clean-recording mode (hides HUD controls for clean screen capture).
 */
@Composable
fun BeryPromoVideoScreen(
  ctaLabel: String = "جرّب bery الآن",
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
      if (elapsedMs < TOTAL_PROMO_MS) {
        elapsedMs = (elapsedMs + frameStep).coerceAtMost(TOTAL_PROMO_MS)
      } else {
        isPlaying = false
      }
    }
  }

  val sceneIndex = ((elapsedMs / SCENE_DURATION_MS).toInt()).coerceIn(0, 4)
  val sceneProgress =
    if (elapsedMs >= TOTAL_PROMO_MS) 1f
    else ((elapsedMs % SCENE_DURATION_MS).toFloat() / SCENE_DURATION_MS.toFloat()).coerceIn(0f, 1f)
  val totalProgress = (elapsedMs.toFloat() / TOTAL_PROMO_MS.toFloat()).coerceIn(0f, 1f)

  val infinite = rememberInfiniteTransition(label = "promo_ambient")
  val orbitAngle by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
    label = "orbit",
  )
  val ambientPulse by infinite.animateFloat(
    initialValue = 0.88f,
    targetValue = 1.14f,
    animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "pulse",
  )
  val shimmerShift by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Restart),
    label = "shimmer",
  )

  val sharePromo: () -> Unit = {
    val text =
      "جرّب تطبيق bery الآن — منصة حوار عالمية سريعة بخوارزميات ذكية لكل دولة، إشعارات المؤيَّدين، الدائرة العائمة، ومكالمات الفيديو!\n$BERY_INVITE_URL"
    val send =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
      }
    runCatching { context.startActivity(Intent.createChooser(send, "مشاركة دعوة bery")) }
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(VoidBlack)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
        ) { showControls = !showControls }
        .safeDrawingPadding(),
  ) {
    // Ambient Animated Particle & Energy Field Canvas
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val cx = w * 0.5f
      val cy = h * 0.45f
      val rad = (w.coerceAtMost(h) * 0.52f) * ambientPulse

      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(ArqAmber.copy(alpha = 0.28f), ArqAzure.copy(alpha = 0.08f), Color.Transparent),
            center = Offset(cx, cy),
            radius = rad,
          ),
        radius = rad,
        center = Offset(cx, cy),
      )

      // Orbiting neon stars / kinetic particles
      for (i in 0 until 20) {
        val angleRad = ((orbitAngle + i * 18f) * PI / 180.0)
        val tier = (i % 3) + 1
        val rx = w * (0.18f + tier * 0.11f)
        val ry = h * (0.14f + tier * 0.10f)
        val px = cx + (cos(angleRad) * rx).toFloat()
        val py = cy + (sin(angleRad * (if (i % 2 == 0) 1.0 else -0.8)) * ry).toFloat()
        val pRadius = if (i % 4 == 0) 4.2f else 2.4f
        drawCircle(
          color = if (i % 2 == 0) ArqAzureLight.copy(alpha = 0.65f) else ArqAmber.copy(alpha = 0.7f),
          radius = pRadius,
          center = Offset(px, py),
        )
      }

      // Rotating dual neon arcs behind focal stage
      val ringSize = w.coerceAtMost(h) * 0.68f
      val topLeft = Offset(cx - ringSize / 2f, cy - ringSize / 2f)
      drawArc(
        color = ArqAmber.copy(alpha = 0.26f),
        startAngle = orbitAngle,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = topLeft,
        size = Size(ringSize, ringSize),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
      )
      drawArc(
        color = ArqAzureLight.copy(alpha = 0.26f),
        startAngle = -orbitAngle * 1.4f + 180f,
        sweepAngle = 95f,
        useCenter = false,
        topLeft = topLeft,
        size = Size(ringSize, ringSize),
        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
      )
    }

    // Top HUD: Progress Bar + Scene Chips + Close
    AnimatedVisibility(
      visible = showControls,
      enter = fadeIn() + slideInVertically { -it },
      exit = fadeOut() + slideOutVertically { -it },
      modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 5-segment Stories-style progress indicator
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          for (i in 0 until 5) {
            val segProg =
              when {
                i < sceneIndex -> 1f
                i > sceneIndex -> 0f
                else -> sceneProgress
              }
            LinearProgressIndicator(
              progress = { segProg },
              color = ArqAzureLight,
              trackColor = CharcoalElevated,
              modifier = Modifier.weight(1f).height(3.5.dp).clip(CircleShape),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
              color = ArqAmberContainer,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, ArqAmber.copy(alpha = 0.5f)),
            ) {
              Text(
                text = "إعلان تشويقي • ${sceneIndex + 1}/5",
                color = ArqAzureLight,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }
          IconButton(onClick = onDismiss, modifier = Modifier.testTag("promo_close_button")) {
            Icon(Icons.Filled.Close, contentDescription = "إغلاق الفيديو", tint = TextPrimary)
          }
        }
      }
    }

    // Center Stage: Animated Scene Choreography
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .widthIn(max = 540.dp)
          .align(Alignment.Center)
          .padding(horizontal = 20.dp, vertical = 72.dp),
      contentAlignment = Alignment.Center,
    ) {
      AnimatedContent(
        targetState = sceneIndex,
        transitionSpec = {
          (fadeIn(tween(420)) + scaleIn(initialScale = 0.90f, animationSpec = tween(420)))
            .togetherWith(fadeOut(tween(260)))
        },
        label = "promo_scene_transition",
      ) { scene ->
        when (scene) {
          0 -> PromoSceneOneIntro(orbitAngle, ambientPulse, shimmerShift)
          1 -> PromoSceneTwoFeedAndReplies(sceneProgress)
          2 -> PromoSceneThreeEndorseAndNotif(sceneProgress)
          3 -> PromoSceneFourBubbleAndVideoCall(sceneProgress, ambientPulse)
          else -> PromoSceneFiveCta(ambientPulse, shimmerShift, ctaLabel, onTryNow, sharePromo)
        }
      }
    }

    // Bottom Playback Controls (Play/Pause, Replay, Scene Jump, Share)
    AnimatedVisibility(
      visible = showControls,
      enter = fadeIn() + slideInVertically { it },
      exit = fadeOut() + slideOutVertically { it },
      modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
      Surface(
        color = ObsidianSurface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = {
                if (elapsedMs >= TOTAL_PROMO_MS) {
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
                    elapsedMs >= TOTAL_PROMO_MS -> Icons.Filled.Replay
                    isPlaying -> Icons.Filled.Pause
                    else -> Icons.Filled.PlayArrow
                  },
                contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                tint = ArqAzureLight,
              )
            }
            IconButton(
              onClick = {
                elapsedMs = 0L
                isPlaying = true
              },
              modifier = Modifier.testTag("promo_replay_button"),
            ) {
              Icon(Icons.Filled.Replay, contentDescription = "إعادة من البداية", tint = TextSecondary)
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            for (s in 0 until 5) {
              val active = s == sceneIndex
              Box(
                modifier =
                  Modifier
                    .minimumInteractiveComponentSize()
                    .clickable {
                      elapsedMs = s * SCENE_DURATION_MS + 100L
                      isPlaying = true
                    }
                    .padding(4.dp),
                contentAlignment = Alignment.Center,
              ) {
                Box(
                  modifier =
                    Modifier
                      .size(if (active) 10.dp else 7.dp)
                      .clip(CircleShape)
                      .background(if (active) ArqAmber else TextMuted.copy(alpha = 0.45f)),
                )
              }
            }
          }

          IconButton(onClick = sharePromo, modifier = Modifier.testTag("promo_share_button")) {
            Icon(Icons.Outlined.Share, contentDescription = "مشاركة الإعلان", tint = ArqAzureLight)
          }
        }
      }
    }
  }
}

@Composable
private fun PromoSceneOneIntro(
  orbitAngle: Float,
  pulse: Float,
  shimmer: Float,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Surface(
        color = Color.Transparent,
        shape = CircleShape,
        border = BorderStroke(2.dp, ArqAzureLight.copy(alpha = 0.6f)),
        modifier = Modifier.size(144.dp).scale(pulse),
      ) {}
      Image(
        painter = painterResource(id = R.drawable.bery_three_feathers_logo_1797627476454),
        contentDescription = "شعار bery",
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(120.dp).clip(CircleShape),
      )
    }

    val brush =
      Brush.linearGradient(
        colors = listOf(ArqAmber, ArqAzureLight, Color.White, ArqAmber),
        start = Offset(shimmer * 260f - 90f, 0f),
        end = Offset(shimmer * 260f + 180f, 0f),
      )
    Text(
      text = "bery",
      style =
        TextStyle(
          brush = brush,
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 48.sp,
          letterSpacing = 6.sp,
        ),
    )

    Text(
      text = "منصة الحوار العالمية الأسرع للنقاش الحر والاكتشاف العشوائي",
      color = TextPrimary,
      fontWeight = FontWeight.Bold,
      fontSize = 20.sp,
      lineHeight = 30.sp,
      textAlign = TextAlign.Center,
    )
    Text(
      text = "لكل دولة خلاصتها وخوارزمياتها — حيث يلتقي أسلوب المنتديات الكلاسيكية مع ذكاء الخوارزميات الحديثة",
      color = TextSecondary,
      fontSize = 14.sp,
      lineHeight = 22.sp,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun PromoSceneTwoFeedAndReplies(progress: Float) {
  val ignited = progress > 0.35f
  val flamePop by animateFloatAsState(
    targetValue = if (ignited) 1.25f else 1f,
    animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium),
    label = "promo_flame",
  )

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(
      text = "منشورات مترابطة وخوارزميات مخصصة",
      color = ArqAzureLight,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 21.sp,
      textAlign = TextAlign.Center,
    )

    // Animated algorithm chips highlight
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf("لك", "المؤيدون والدائرة", "عشوائي").forEachIndexed { idx, label ->
        val active = ((progress * 3f).toInt().coerceIn(0, 2)) == idx
        Surface(
          color = if (active) ArqAmber else CharcoalElevated,
          shape = RoundedCornerShape(18.dp),
        ) {
          Text(
            text = label,
            color = if (active) Color.White else TextSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }
    }

    // Animated mock post card with photo + flame + 4chan replies
    Surface(
      color = VoidBlack,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, ArqAmber.copy(alpha = 0.4f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
          Text("نور العلي • منذ لحظات", color = GreentextLime, fontWeight = FontWeight.Bold, fontSize = 13.sp)
          Surface(color = ArqAmberContainer, shape = RoundedCornerShape(8.dp)) {
            Text("مؤيَّد", color = ArqAzureLight, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
          }
        }
        Image(
          painter = painterResource(id = R.drawable.img_post_architecture_1797612725814),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp)),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
              Icons.Rounded.LocalFireDepartment,
              contentDescription = null,
              tint = if (ignited) FlameOrange else TextSecondary,
              modifier = Modifier.size(19.dp).scale(flamePop),
            )
            Text(
              text = if (ignited) "25" else "24",
              color = if (ignited) FlameOrange else TextSecondary,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, tint = ArqAzureLight, modifier = Modifier.size(17.dp))
            Text("12 رد", color = TextSecondary, fontSize = 12.sp)
          }
        }
        AnimatedVisibility(visible = progress > 0.25f) {
          Surface(color = ObsidianSurface, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
            Text("> تصميم رهيب وبسيط بدون تعقيد!", color = GreentextLime, fontSize = 11.5.sp, modifier = Modifier.padding(8.dp))
          }
        }
        AnimatedVisibility(visible = progress > 0.55f) {
          Surface(color = ObsidianSurface, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
            Text(">> أوافقك تماماً، التطبيق سريع جداً", color = TextSecondary, fontSize = 11.5.sp, modifier = Modifier.padding(8.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun PromoSceneThreeEndorseAndNotif(progress: Float) {
  val endorsed = progress > 0.25f
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Text(
      text = "إشعارات ذكية للمؤيَّدين فقط",
      color = ArqAzureLight,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 22.sp,
      textAlign = TextAlign.Center,
    )

    // Animated Endorse toggle pill
    Surface(
      color = if (endorsed) ArqAmber else CharcoalElevated,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, ArqAzureLight.copy(alpha = 0.6f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Text(
          text = if (endorsed) "مؤيَّد ✓ ستصلك إشعاراته فوراً" else "اضغط تأييد",
          color = Color.White,
          fontWeight = FontWeight.Bold,
          fontSize = 13.5.sp,
        )
      }
    }

    // Animated rich media notification card
    AnimatedVisibility(
      visible = progress > 0.35f,
      enter = slideInVertically { -it / 2 } + fadeIn(),
    ) {
      Surface(
        color = CharcoalElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ArqAmber.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("إشعار مباشر • المؤيَّد طارق", color = ArqAzureLight, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("الآن", color = TextMuted, fontSize = 11.sp)
          }
          Text("نشر صورة جديدة للسماء ليلاً — شاهد وعلّق من الإشعار مباشرة!", color = TextPrimary, fontSize = 13.sp)
          Image(
            painter = painterResource(id = R.drawable.img_post_astronomy_1797612724142),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp)),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("إشعال", "تعليق", "مراسلة صديق", "تحديث").forEachIndexed { idx, act ->
              val lit = ((progress * 4f).toInt() % 4) == idx
              Surface(color = if (lit) ArqAmber else ObsidianSurface, shape = RoundedCornerShape(8.dp)) {
                Text(act, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PromoSceneFourBubbleAndVideoCall(
  progress: Float,
  pulse: Float,
) {
  val bubbleOffsetX = (sin(progress * PI * 2.0) * 42.0).roundToInt()

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Text(
      text = "دائرة عائمة ومكالمات فيديو",
      color = ArqAzureLight,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 22.sp,
      textAlign = TextAlign.Center,
    )

    // Floating Bubble Animated Card
    Surface(
      color = CharcoalElevated,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, ArqAzureLight.copy(alpha = 0.5f)),
      modifier = Modifier.fillMaxWidth().offset { IntOffset(bubbleOffsetX, 0) },
    ) {
      Row(
        modifier = Modifier.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(color = Color.Black, shape = CircleShape, border = BorderStroke(1.5.dp, ArqAmber), modifier = Modifier.size(48.dp)) {
          Image(
            painter = painterResource(id = R.drawable.bery_three_feathers_logo_1797627476454),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape),
          )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Outlined.BubbleChart, contentDescription = null, tint = ArqAzureLight, modifier = Modifier.size(16.dp))
            Text("الدائرة العائمة الذكية", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
          }
          Text(
            text = "اسحب لتقليب المنشورات والوسائط والدردشة فوق أي تطبيق آخر",
            color = TextSecondary,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    // In-Chat Video Call Live Card
    Surface(
      color = ObsidianSurface,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, GreentextLime.copy(alpha = 0.55f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Surface(
          color = ArqAmber,
          shape = CircleShape,
          modifier = Modifier.size(54.dp).scale(pulse),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Videocam, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
          }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("مكالمات فيديو داخل الشات", color = GreentextLime, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
          Text("تواصل بالصوت والصورة مع أصدقائك مع حماية كاملة وحظر فوري للمزعجين.", color = TextSecondary, fontSize = 12.sp, lineHeight = 18.sp)
        }
      }
    }
  }
}

@Composable
private fun PromoSceneFiveCta(
  pulse: Float,
  shimmer: Float,
  ctaLabel: String,
  onTryNow: () -> Unit,
  onSharePromo: () -> Unit,
) {
  val brush =
    Brush.linearGradient(
      colors = listOf(ArqAmber, ArqAzureLight, Color.White, ArqAmber),
      start = Offset(shimmer * 240f - 80f, 0f),
      end = Offset(shimmer * 240f + 160f, 0f),
    )

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Image(
      painter = painterResource(id = R.drawable.bery_three_feathers_logo_1797627476454),
      contentDescription = "شعار bery",
      contentScale = ContentScale.Crop,
      modifier = Modifier.size(96.dp).scale(pulse).clip(CircleShape),
    )

    Text(
      text = "انضم إلى bery اليوم",
      style =
        TextStyle(
          brush = brush,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 30.sp,
        ),
      textAlign = TextAlign.Center,
    )

    Text(
      text = "حرية النقاش العالمي، خلاصات وخوارزميات مخصصة لكل دولة، حماية بـ 10 بلاغات، ودائرة عائمة ذكية.",
      color = TextSecondary,
      fontSize = 14.5.sp,
      lineHeight = 23.sp,
      textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(6.dp))

    Button(
      onClick = onTryNow,
      colors = ButtonDefaults.buttonColors(containerColor = ArqAmber, contentColor = Color.White),
      shape = RoundedCornerShape(16.dp),
      modifier =
        Modifier
          .fillMaxWidth()
          .height(54.dp)
          .scale(1f + (pulse - 1f) * 0.25f)
          .testTag("promo_try_now_button"),
    ) {
      Text(ctaLabel, fontWeight = FontWeight.ExtraBold, fontSize = 16.5.sp)
    }

    OutlinedButton(
      onClick = onSharePromo,
      border = BorderStroke(1.dp, ArqAzureLight.copy(alpha = 0.65f)),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("promo_cta_share_button"),
    ) {
      Icon(Icons.Outlined.Share, contentDescription = null, tint = ArqAzureLight, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text("مشاركة الإعلان ودعوة الأصدقاء", color = ArqAzureLight, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
  }
}
