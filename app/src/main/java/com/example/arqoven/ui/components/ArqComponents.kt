package com.example.arqoven.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.arqoven.data.ArqMediaItem
import com.example.arqoven.util.ARQ_URL_TAG
import com.example.arqoven.util.ArqAudioPlayer
import com.example.arqoven.util.ArqMediaHelper
import com.example.arqoven.util.ArqTextUtils
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAzure
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SlateHighlight
import com.example.ui.theme.TextBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Reusable shimmer loading bar for smooth skeleton states without jank.
 */
@Composable
fun BeryShimmerBox(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 8.dp,
) {
  val shift by rememberInfiniteTransition(label = "shimmer").animateFloat(
    initialValue = -300f,
    targetValue = 900f,
    animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Restart),
    label = "shimmer_shift",
  )
  val brush =
    Brush.linearGradient(
      colors = listOf(ObsidianSurface, SlateHighlight, ObsidianSurface),
      start = Offset(shift, 0f),
      end = Offset(shift + 320f, 160f),
    )
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(cornerRadius))
        .background(brush),
  )
}

@Composable
fun BeryFeedSkeletonLoader(count: Int = 3, modifier: Modifier = Modifier) {
  Column(
    modifier = modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(22.dp),
  ) {
    repeat(count) { idx ->
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          BeryShimmerBox(modifier = Modifier.size(38.dp), cornerRadius = 19.dp)
          Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            BeryShimmerBox(modifier = Modifier.fillMaxWidth(0.38f).height(12.dp))
            BeryShimmerBox(modifier = Modifier.fillMaxWidth(0.22f).height(10.dp))
          }
        }
        BeryShimmerBox(modifier = Modifier.fillMaxWidth(0.75f).height(14.dp))
        BeryShimmerBox(modifier = Modifier.fillMaxWidth().height(12.dp))
        if (idx % 2 == 0) {
          BeryShimmerBox(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f), cornerRadius = 14.dp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          BeryShimmerBox(modifier = Modifier.width(56.dp).height(14.dp))
          BeryShimmerBox(modifier = Modifier.width(56.dp).height(14.dp))
          BeryShimmerBox(modifier = Modifier.width(56.dp).height(14.dp))
        }
      }
    }
  }
}

/**
 * Upgraded bery brand header with luminous cobalt-to-cyan lotus mark and clean native wordmark.
 */
@Composable
fun ArqovenBrandHeader(
  modifier: Modifier = Modifier,
  compact: Boolean = false,
  trailing: @Composable (() -> Unit)? = null,
) {
  val shimmer by rememberInfiniteTransition(label = "bery_wordmark").animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(3800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "shimmer_pos",
  )

  Row(
    modifier = modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = if (compact) 8.dp else 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = if (trailing == null) Arrangement.Center else Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      BeryOriginalLotusLogo(size = if (compact) 34.dp else 48.dp)
      Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        val wordmarkBrush =
          Brush.linearGradient(
            colors = listOf(Color(0xFF38BDF8), Color(0xFF2F81F7), Color(0xFF10B981)),
            start = Offset(shimmer * 220f - 100f, 0f),
            end = Offset(shimmer * 220f + 160f, 0f),
          )
        Text(
          text = "Bery",
          style =
            TextStyle(
              brush = wordmarkBrush,
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = if (compact) 21.sp else 26.sp,
              letterSpacing = 1.5.sp,
            ),
        )
        if (!compact) {
          Text(
            text = "BY ARQOVEN",
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 8.5.sp,
            letterSpacing = 2.2.sp,
            color = ArqAzure,
          )
        }
      }
    }
    trailing?.invoke()
  }
}

@Composable
fun BeryOriginalLotusLogo(size: Dp = 48.dp) {
  Surface(
    color = Color.Black,
    shape = CircleShape,
    border = BorderStroke(1.2.dp, Color(0xFF2F81F7).copy(alpha = 0.7f)),
    modifier = Modifier.size(size),
  ) {
    Image(
      painter = painterResource(id = R.drawable.bery_blue_cherries_v2_1797716218114),
      contentDescription = "شعار Bery",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize().clip(CircleShape),
    )
  }
}

@Composable
fun ArqovenCompanyBadge(
  compact: Boolean = false,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
  ) {
    Surface(
      color = Color.White,
      shape = RoundedCornerShape(if (compact) 8.dp else 12.dp),
      border = BorderStroke(1.dp, HairlineBorder),
      modifier = Modifier.size(if (compact) 30.dp else 44.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.ic_arqoven_emblem),
        contentDescription = "شعار شركة ARQOVEN",
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize().padding(if (compact) 3.dp else 4.dp),
      )
    }
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
      Text(
        text = "ARQOVEN",
        color = Color(0xFFE6EDF3),
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = if (compact) 12.sp else 16.sp,
        letterSpacing = if (compact) 2.sp else 3.sp,
      )
      Text(
        text = if (compact) "TECHNOLOGY GROUP" else "TECHNOLOGY · SYSTEMS · INNOVATION",
        color = ArqAzureLight,
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = if (compact) 8.sp else 9.sp,
        letterSpacing = 1.4.sp,
      )
    }
  }
}

@Composable
fun ArqAvatarImage(
  avatarSource: String?,
  displayName: String,
  size: Dp = 38.dp,
  isTopAuthor: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val bitmap = remember(avatarSource) { ArqMediaHelper.decodeDataUrlBitmap(avatarSource) }
  val resId = remember(avatarSource) { ArqMediaHelper.resolveDrawableResId(context, avatarSource) }
  val borderColor = if (isTopAuthor) ArqAzure else HairlineBorder
  val initials = displayName.trim().take(2).ifBlank { "ع" }

  Surface(
    modifier = modifier.size(size),
    shape = CircleShape,
    color = CharcoalElevated,
    border = BorderStroke(if (isTopAuthor) 1.5.dp else 1.dp, borderColor),
  ) {
    when {
      bitmap != null ->
        Image(
          bitmap = bitmap.asImageBitmap(),
          contentDescription = "صورة $displayName",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize().clip(CircleShape),
        )
      resId != 0 ->
        Image(
          painter = painterResource(resId),
          contentDescription = "صورة $displayName",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize().clip(CircleShape),
        )
      !avatarSource.isNullOrBlank() && avatarSource.startsWith("http") ->
        AsyncImage(
          model = avatarSource,
          contentDescription = "صورة $displayName",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize().clip(CircleShape),
        )
      else ->
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
          Text(
            text = initials,
            color = if (isTopAuthor) ArqAzureLight else TextSecondary,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.36f).sp,
          )
        }
    }
  }
}

@Composable
fun ArqRichText(
  text: String,
  readingScale: Float = 1.0f,
  collapsedMaxLines: Int = 5,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val annotated = remember(text) { ArqTextUtils.formatRichPostText(text) }
  var expanded by remember(text) { mutableStateOf(false) }
  var isOverflowing by remember(text) { mutableStateOf(false) }
  var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

  Column(modifier = modifier.animateContentSize()) {
    Text(
      text = annotated,
      style =
        MaterialTheme.typography.bodyLarge.copy(
          fontSize = (14.5f * readingScale).sp,
          lineHeight = (22.5f * readingScale).sp,
          color = TextPrimary,
        ),
      maxLines = if (expanded) Int.MAX_VALUE else collapsedMaxLines,
      overflow = TextOverflow.Ellipsis,
      onTextLayout = { result ->
        layoutResult = result
        if (!expanded) isOverflowing = result.hasVisualOverflow || result.lineCount > collapsedMaxLines
      },
      modifier =
        Modifier.pointerInput(annotated) {
          detectTapGestures { offset ->
            val layout = layoutResult ?: return@detectTapGestures
            val pos = layout.getOffsetForPosition(offset)
            val url =
              annotated
                .getStringAnnotations(tag = ARQ_URL_TAG, start = pos, end = pos)
                .firstOrNull()
                ?.item
            if (url != null) {
              runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
              }
            }
          }
        },
    )
    if (isOverflowing || expanded) {
      Text(
        text = if (expanded) "عرض أقل" else "عرض المزيد",
        color = ArqAzureLight,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium,
        modifier =
          Modifier
            .minimumInteractiveComponentSize()
            .clickable { expanded = !expanded }
            .padding(vertical = 2.dp)
            .testTag("toggle_show_more_button"),
      )
    }
  }
}

@Composable
fun BeryExpandableText(
  text: String,
  style: TextStyle,
  collapsedMaxLines: Int = 3,
  fontWeight: FontWeight? = null,
  modifier: Modifier = Modifier,
) {
  var expanded by remember(text) { mutableStateOf(false) }
  var isOverflowing by remember(text) { mutableStateOf(false) }
  Column(modifier = modifier.animateContentSize()) {
    Text(
      text = text,
      style = style,
      fontWeight = fontWeight,
      maxLines = if (expanded) Int.MAX_VALUE else collapsedMaxLines,
      overflow = TextOverflow.Ellipsis,
      onTextLayout = { res ->
        if (!expanded) isOverflowing = res.hasVisualOverflow || res.lineCount > collapsedMaxLines
      },
    )
    if (isOverflowing || expanded) {
      Text(
        text = if (expanded) "عرض أقل" else "عرض المزيد",
        color = ArqAzureLight,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium,
        modifier =
          Modifier
            .minimumInteractiveComponentSize()
            .clickable { expanded = !expanded }
            .padding(vertical = 2.dp),
      )
    }
  }
}

@Composable
fun ArqPlatformLinkRow(
  urls: List<String>,
  modifier: Modifier = Modifier,
) {
  if (urls.isEmpty()) return
  val context = LocalContext.current
  var expanded by remember(urls) { mutableStateOf(false) }
  val visibleUrls = if (expanded || urls.size <= 3) urls else urls.take(3)

  Row(
    modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    visibleUrls.forEach { url ->
      val info = remember(url) { ArqTextUtils.classifyPlatform(url) }
      Surface(
        color = info.color.copy(alpha = 0.88f),
        shape = RoundedCornerShape(8.dp),
        modifier =
          Modifier
            .minimumInteractiveComponentSize()
            .clickable {
              runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.url)))
              }
            }
            .testTag("link_chip_${info.name.lowercase()}"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Link,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = info.name,
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
    if (!expanded && urls.size > 3) {
      Surface(
        color = SlateHighlight,
        shape = RoundedCornerShape(8.dp),
        modifier =
          Modifier
            .minimumInteractiveComponentSize()
            .clickable { expanded = true },
      ) {
        Box(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Outlined.MoreHoriz,
            contentDescription = "عرض كل الروابط",
            tint = TextBright,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}

@Composable
fun ArqMediaGrid(
  mediaItems: List<ArqMediaItem>,
  onImageClick: (index: Int) -> Unit,
  compact: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val images = remember(mediaItems) { mediaItems.filter { it.type == "image" && it.url.isNotBlank() } }
  val audios = remember(mediaItems) { mediaItems.filter { it.type == "audio" && it.url.isNotBlank() } }
  var showAllImages by remember(mediaItems) { mutableStateOf(false) }

  Column(
    modifier = modifier.fillMaxWidth().animateContentSize(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    when (images.size) {
      0 -> Unit
      1 -> {
        val rawRatio = images[0].aspectRatio
        val ratio =
          when {
            compact -> 1f
            rawRatio in 0.62f..2.1f -> rawRatio
            else -> 4f / 3f
          }
        ArqMediaImageTile(
          source = images[0].url,
          contentDescription = images[0].name.ifBlank { "صورة مرفقة" },
          modifier =
            Modifier
              .fillMaxWidth()
              .aspectRatio(ratio)
              .clip(RoundedCornerShape(14.dp))
              .clickable { onImageClick(0) }
              .testTag("post_image_0"),
        )
      }
      2 -> {
        val r0 = images[0].aspectRatio.takeIf { it in 0.6f..1.8f } ?: 0.92f
        val r1 = images[1].aspectRatio.takeIf { it in 0.6f..1.8f } ?: 0.92f
        val avgRatio = ((r0 + r1) / 2f).coerceIn(0.75f, 1.35f)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          images.forEachIndexed { idx, item ->
            ArqMediaImageTile(
              source = item.url,
              contentDescription = item.name.ifBlank { "صورة ${idx + 1}" },
              modifier =
                Modifier
                  .weight(1f)
                  .aspectRatio(avgRatio)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onImageClick(idx) }
                  .testTag("post_image_$idx"),
            )
          }
        }
      }
      3 -> {
        val leadRatio = images[0].aspectRatio.takeIf { it in 0.7f..1.5f } ?: 0.88f
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          ArqMediaImageTile(
            source = images[0].url,
            contentDescription = images[0].name.ifBlank { "صورة 1" },
            modifier =
              Modifier
                .weight(1.28f)
                .aspectRatio(leadRatio)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onImageClick(0) }
                .testTag("post_image_0"),
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            images.drop(1).forEachIndexed { offset, item ->
              val idx = offset + 1
              ArqMediaImageTile(
                source = item.url,
                contentDescription = item.name.ifBlank { "صورة ${idx + 1}" },
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.42f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onImageClick(idx) }
                    .testTag("post_image_$idx"),
              )
            }
          }
        }
      }
      else -> {
        val displayed = if (showAllImages) images else images.take(4)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          displayed.chunked(2).forEachIndexed { rowIdx, pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              pair.forEachIndexed { colIdx, item ->
                val idx = rowIdx * 2 + colIdx
                val remaining = images.size - 4
                Box(modifier = Modifier.weight(1f)) {
                  ArqMediaImageTile(
                    source = item.url,
                    contentDescription = item.name.ifBlank { "صورة ${idx + 1}" },
                    modifier =
                      Modifier
                        .fillMaxWidth()
                        .aspectRatio(if (rowIdx == 0) 1.05f else 1.25f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onImageClick(idx) }
                        .testTag("post_image_$idx"),
                  )
                  if (!showAllImages && idx == 3 && remaining > 0) {
                    Box(
                      modifier =
                        Modifier
                          .matchParentSize()
                          .clip(RoundedCornerShape(12.dp))
                          .background(Color.Black.copy(alpha = 0.62f))
                          .clickable { showAllImages = true },
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = "+$remaining عرض المزيد",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                      )
                    }
                  }
                }
              }
              if (pair.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
          if (showAllImages && images.size > 4) {
            Text(
              text = "عرض أقل",
              color = ArqAzureLight,
              fontSize = 12.sp,
              fontWeight = FontWeight.Medium,
              modifier =
                Modifier
                  .minimumInteractiveComponentSize()
                  .clickable { showAllImages = false }
                  .padding(vertical = 2.dp),
            )
          }
        }
      }
    }

    audios.forEachIndexed { idx, audio ->
      ArqAudioBubble(item = audio, modifier = Modifier.fillMaxWidth().testTag("post_audio_$idx"))
    }
  }
}

@Composable
private fun ArqMediaImageTile(
  source: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val resId = remember(source) { ArqMediaHelper.resolveDrawableResId(context, source) }
  val bitmap = remember(source) { ArqMediaHelper.decodeDataUrlBitmap(source) }

  Box(modifier = modifier.background(ObsidianSurface), contentAlignment = Alignment.Center) {
    when {
      resId != 0 -> {
        Image(
          painter = painterResource(resId),
          contentDescription = contentDescription,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      bitmap != null -> {
        Image(
          bitmap = bitmap.asImageBitmap(),
          contentDescription = contentDescription,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      source.startsWith("http") -> {
        SubcomposeAsyncImage(
          model = source,
          contentDescription = contentDescription,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
          loading = {
            BeryShimmerBox(modifier = Modifier.fillMaxSize(), cornerRadius = 0.dp)
          },
          error = {
            Column(
              modifier = Modifier.fillMaxSize().background(CharcoalElevated),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.Outlined.BrokenImage,
                contentDescription = "تعذر تحميل الصورة",
                tint = TextMuted,
                modifier = Modifier.size(28.dp),
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text("تعذر عرض الوسائط", color = TextMuted, fontSize = 11.sp)
            }
          },
        )
      }
      else -> {
        Column(
          modifier = Modifier.fillMaxSize().background(CharcoalElevated),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Outlined.BrokenImage,
            contentDescription = "وسائط غير متاحة",
            tint = TextMuted,
            modifier = Modifier.size(28.dp),
          )
        }
      }
    }
  }
}

@Composable
fun ArqAudioBubble(
  item: ArqMediaItem,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val player = remember { ArqAudioPlayer() }
  val speeds = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f) }

  var isPlaying by remember { mutableStateOf(false) }
  var progressMs by remember { mutableIntStateOf(0) }
  var durationMs by remember { mutableIntStateOf((item.durationSec * 1000).coerceAtLeast(1000)) }
  var speedIdx by remember { mutableIntStateOf(2) }
  var showSettings by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  DisposableEffect(Unit) { onDispose { player.release() } }

  LaunchedEffect(isPlaying) {
    while (isPlaying) {
      progressMs = player.currentPosition()
      val d = player.duration()
      if (d > 0) durationMs = d
      delay(200L)
    }
  }

  Surface(
    modifier = modifier,
    color = CharcoalElevated,
    shape = RoundedCornerShape(12.dp),
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        IconButton(
          onClick = {
            if (isPlaying) {
              player.pause()
              isPlaying = false
            } else {
              errorText = null
              scope.launch {
                val path = ArqMediaHelper.materializeAudioPath(context, item.url)
                if (path == null) {
                  errorText = "تعذر تشغيل المقطع"
                  return@launch
                }
                val started =
                  player.play(
                    filePath = path,
                    speed = speeds[speedIdx],
                    onPrepared = { dur -> if (dur > 0) durationMs = dur },
                    onComplete = {
                      isPlaying = false
                      progressMs = 0
                    },
                  )
                isPlaying = started
                if (!started) errorText = "الملف الصوتي غير متوفر"
              }
            }
          },
          modifier = Modifier.testTag("audio_play_button"),
        ) {
          Surface(color = ArqAmber, shape = CircleShape, modifier = Modifier.size(34.dp)) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (isPlaying) "إيقاف" else "تشغيل",
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Slider(
            value = progressMs.toFloat().coerceIn(0f, durationMs.toFloat()),
            onValueChange = {
              progressMs = it.toInt()
              player.seekTo(progressMs)
            },
            valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
            colors =
              SliderDefaults.colors(
                thumbColor = ArqAzureLight,
                activeTrackColor = ArqAmber,
                inactiveTrackColor = HairlineBorder,
              ),
            modifier = Modifier.height(22.dp),
          )
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(ArqTextUtils.formatDuration(progressMs / 1000), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(ArqTextUtils.formatDuration(durationMs / 1000), style = MaterialTheme.typography.labelSmall, color = TextMuted)
          }
        }

        Box {
          IconButton(onClick = { showSettings = true }, modifier = Modifier.testTag("audio_settings_button")) {
            Icon(Icons.Outlined.Tune, contentDescription = "إعدادات الصوت", tint = TextSecondary, modifier = Modifier.size(18.dp))
          }
          DropdownMenu(
            expanded = showSettings,
            onDismissRequest = { showSettings = false },
            containerColor = SlateHighlight,
          ) {
            speeds.forEachIndexed { idx, sp ->
              DropdownMenuItem(
                text = {
                  Text(
                    text = "السرعة ${sp}x",
                    color = if (idx == speedIdx) ArqAzureLight else TextBright,
                    fontWeight = if (idx == speedIdx) FontWeight.Bold else FontWeight.Normal,
                  )
                },
                onClick = {
                  speedIdx = idx
                  player.setSpeed(sp)
                  showSettings = false
                },
              )
            }
          }
        }
      }
      AnimatedVisibility(visible = !errorText.isNullOrBlank()) {
        Text(
          text = errorText.orEmpty(),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.padding(start = 8.dp),
        )
      }
    }
  }
}
