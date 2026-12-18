package com.example.arqoven.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.arqoven.util.ArqMediaHelper
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidBlack

@Composable
fun ArqMediaGalleryScreen(
  imageSources: List<String>,
  initialIndex: Int,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)
  if (imageSources.isEmpty()) {
    onDismiss()
    return
  }

  val safeStart = initialIndex.coerceIn(0, imageSources.lastIndex)
  val pagerState = rememberPagerState(initialPage = safeStart, pageCount = { imageSources.size })

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(VoidBlack)
        .safeDrawingPadding(),
  ) {
    HorizontalPager(
      state = pagerState,
      modifier = Modifier.fillMaxSize(),
    ) { page ->
      val context = LocalContext.current
      val source = imageSources[page]
      val resId = remember(source) { ArqMediaHelper.resolveDrawableResId(context, source) }
      val bmp = remember(source) { ArqMediaHelper.decodeDataUrlBitmap(source) }
      var scale by remember(page) { mutableFloatStateOf(1f) }
      var offset by remember(page) { mutableStateOf(Offset.Zero) }

      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
              detectTransformGestures { _, pan, zoom, _ ->
                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                scale = nextScale
                offset = if (nextScale > 1.05f) offset + pan else Offset.Zero
              }
            },
        contentAlignment = Alignment.Center,
      ) {
        val imgModifier =
          Modifier
            .fillMaxSize()
            .graphicsLayer {
              scaleX = scale
              scaleY = scale
              translationX = offset.x
              translationY = offset.y
            }
        when {
          resId != 0 ->
            Image(
              painter = painterResource(resId),
              contentDescription = "صورة ${page + 1}",
              contentScale = ContentScale.Fit,
              modifier = imgModifier,
            )
          bmp != null ->
            Image(
              bitmap = bmp.asImageBitmap(),
              contentDescription = "صورة ${page + 1}",
              contentScale = ContentScale.Fit,
              modifier = imgModifier,
            )
          else ->
            AsyncImage(
              model = source,
              contentDescription = "صورة ${page + 1}",
              contentScale = ContentScale.Fit,
              modifier = imgModifier,
            )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "${pagerState.currentPage + 1} / ${imageSources.size}",
        color = TextPrimary,
        fontFamily = JetBrainsMonoFamily,
        style = MaterialTheme.typography.titleSmall,
      )
      IconButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("gallery_close_button"),
      ) {
        Icon(Icons.Filled.Close, contentDescription = "إغلاق المعرض", tint = TextPrimary)
      }
    }
  }
}
