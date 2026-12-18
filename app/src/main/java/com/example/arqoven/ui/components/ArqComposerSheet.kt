package com.example.arqoven.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.arqoven.data.ArqMediaItem
import com.example.arqoven.data.ArqQuotedPost
import com.example.arqoven.util.ArqMediaHelper
import com.example.arqoven.util.ArqTextUtils
import com.example.arqoven.util.ArqVoiceRecorder
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAmberBright
import com.example.ui.theme.ArqAzure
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArqComposerSheet(
  title: String,
  initialSubject: String = "",
  initialContent: String = "",
  showSubjectField: Boolean = true,
  isEditing: Boolean = false,
  quotedPost: ArqQuotedPost? = null,
  isSubmitting: Boolean = false,
  submitLabel: String = "نشر",
  onDismiss: () -> Unit,
  onSubmit: (subject: String, content: String, media: List<ArqMediaItem>) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val recorder = remember(context) { ArqVoiceRecorder(context) }

  var subject by remember { mutableStateOf(initialSubject) }
  var content by remember { mutableStateOf(initialContent) }
  val mediaItems = remember { mutableStateListOf<ArqMediaItem>() }
  var isProcessingMedia by remember { mutableStateOf(false) }
  var isRecording by remember { mutableStateOf(false) }
  var recordSeconds by remember { mutableIntStateOf(0) }
  var localError by remember { mutableStateOf<String?>(null) }

  DisposableEffect(Unit) {
    onDispose { if (isRecording) recorder.cancel() }
  }

  LaunchedEffect(isRecording) {
    recordSeconds = 0
    while (isRecording) {
      delay(1000L)
      recordSeconds++
      if (recordSeconds >= 45) {
        val file = recorder.stop()
        isRecording = false
        if (file != null) {
          isProcessingMedia = true
          val url = ArqMediaHelper.encodeVoiceDataUrl(file) ?: file.absolutePath
          mediaItems.add(
            ArqMediaItem(
              type = "audio",
              url = url,
              name = "ملاحظة صوتية (${ArqTextUtils.formatDuration(recordSeconds)})",
              durationSec = recordSeconds,
            )
          )
          isProcessingMedia = false
        }
      }
    }
  }

  val photoPicker =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4),
    ) { uris ->
      if (uris.isEmpty()) return@rememberLauncherForActivityResult
      localError = null
      isProcessingMedia = true
      scope.launch {
        val room = (4 - mediaItems.size).coerceAtLeast(0)
        for ((idx, uri) in uris.take(room).withIndex()) {
          val encoded = ArqMediaHelper.encodeCompressedImageDataUrl(context, uri)
          if (encoded != null) {
            mediaItems.add(ArqMediaItem(type = "image", url = encoded, name = "صورة_${idx + 1}.jpg"))
          } else {
            localError = "تعذر ضغط إحدى الصور"
          }
        }
        isProcessingMedia = false
      }
    }

  val micPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
      if (granted) {
        localError = null
        val started = recorder.start()
        if (started != null) {
          isRecording = true
        } else {
          localError = "تعذر تشغيل الميكروفون"
        }
      } else {
        localError = "يرجى السماح بصلاحية الميكروفون لتسجيل الصوت"
      }
    }

  val fieldColors =
    OutlinedTextFieldDefaults.colors(
      focusedBorderColor = ArqAmber,
      unfocusedBorderColor = HairlineBorder,
      focusedTextColor = TextPrimary,
      unfocusedTextColor = TextPrimary,
      cursorColor = ArqAmber,
      focusedContainerColor = CharcoalElevated,
      unfocusedContainerColor = CharcoalElevated,
    )

  ModalBottomSheet(
    onDismissRequest = {
      if (isRecording) recorder.cancel()
      onDismiss()
    },
    sheetState = sheetState,
    containerColor = ObsidianSurface,
    contentColor = TextPrimary,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .imePadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 18.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          color = ArqAmberBright,
        )
        IconButton(onClick = {
          if (isRecording) recorder.cancel()
          onDismiss()
        }) {
          Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = TextSecondary)
        }
      }

      if (quotedPost != null) {
        Surface(
          color = CharcoalElevated,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, ArqAzure.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(Icons.Outlined.FormatQuote, null, tint = ArqAzureLight, modifier = Modifier.size(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(quotedPost.authorName, color = GreentextLime, style = MaterialTheme.typography.labelMedium)
              Text(
                quotedPost.subject.ifBlank { quotedPost.excerpt },
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
              )
            }
          }
        }
      }

      if (showSubjectField) {
        OutlinedTextField(
          value = subject,
          onValueChange = { if (it.length <= 160) subject = it },
          label = { Text("العنوان (اختياري)") },
          singleLine = true,
          colors = fieldColors,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("composer_subject_input"),
        )
      }

      OutlinedTextField(
        value = content,
        onValueChange = { if (it.length <= 4000) content = it },
        label = { Text("اكتب رسالتك... (ابدأ السطر بـ > للاقتباس الأخضر)") },
        minLines = 4,
        maxLines = 10,
        colors = fieldColors,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("composer_content_input"),
      )

      Text(
        text = "${content.length} / 4000",
        color = TextMuted,
        style = MaterialTheme.typography.labelSmall,
        modifier = Modifier.align(Alignment.End),
      )

      // Attached Media Previews
      if (mediaItems.isNotEmpty()) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          mediaItems.forEachIndexed { idx, item ->
            if (item.type == "image") {
              val bmp = remember(item.url) { ArqMediaHelper.decodeDataUrlBitmap(item.url) }
              Box(modifier = Modifier.size(78.dp).clip(RoundedCornerShape(10.dp)).background(CharcoalElevated)) {
                if (bmp != null) {
                  Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                }
                IconButton(
                  onClick = { mediaItems.removeAt(idx) },
                  modifier = Modifier.align(Alignment.TopEnd).size(48.dp),
                ) {
                  Surface(color = VoidBlack.copy(alpha = 0.78f), shape = CircleShape, modifier = Modifier.size(22.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "إزالة", tint = TextPrimary, modifier = Modifier.padding(3.dp))
                  }
                }
              }
            } else {
              Surface(
                color = CharcoalElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ArqAzure.copy(alpha = 0.45f)),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(Icons.Filled.Mic, null, tint = ArqAzureLight, modifier = Modifier.size(16.dp))
                  Text(item.name, color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                  IconButton(onClick = { mediaItems.removeAt(idx) }) {
                    Icon(Icons.Outlined.DeleteOutline, "حذف الصوت", tint = FireCoral, modifier = Modifier.size(18.dp))
                  }
                }
              }
            }
          }
        }
      }

      if (isRecording) {
        Surface(
          color = FireCoral.copy(alpha = 0.14f),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, FireCoral.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Filled.Mic, null, tint = FireCoral, modifier = Modifier.size(18.dp))
              Text(
                text = "جاري التسجيل... ${ArqTextUtils.formatDuration(recordSeconds)}",
                color = FireCoral,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium,
              )
            }
            Row {
              IconButton(
                onClick = {
                  recorder.cancel()
                  isRecording = false
                },
              ) {
                Icon(Icons.Outlined.DeleteOutline, "إلغاء التسجيل", tint = TextSecondary)
              }
              IconButton(
                onClick = {
                  val file = recorder.stop()
                  isRecording = false
                  if (file != null) {
                    isProcessingMedia = true
                    scope.launch {
                      val url = ArqMediaHelper.encodeVoiceDataUrl(file) ?: file.absolutePath
                      mediaItems.add(
                        ArqMediaItem(
                          type = "audio",
                          url = url,
                          name = "ملاحظة صوتية (${ArqTextUtils.formatDuration(recordSeconds)})",
                          durationSec = recordSeconds.coerceAtLeast(1),
                        )
                      )
                      isProcessingMedia = false
                    }
                  }
                },
                modifier = Modifier.testTag("stop_record_button"),
              ) {
                Icon(Icons.Filled.Stop, "إيقاف التسجيل وحفظه", tint = FireCoral)
              }
            }
          }
        }
      }

      if (!localError.isNullOrBlank()) {
        Text(
          text = localError.orEmpty(),
          color = FireCoral,
          style = MaterialTheme.typography.bodySmall,
        )
      }

      // Bottom Attachment & Submit Bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        if (!isEditing) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              enabled = mediaItems.size < 4 && !isProcessingMedia && !isRecording,
              onClick = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              },
              modifier = Modifier.testTag("composer_pick_images_button"),
            ) {
              Icon(
                Icons.Outlined.AddPhotoAlternate,
                contentDescription = "إضافة صور",
                tint = if (mediaItems.size < 4) ArqAzureLight else TextMuted,
              )
            }
            IconButton(
              enabled = mediaItems.size < 4 && !isProcessingMedia && !isRecording,
              onClick = {
                val granted =
                  ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
                if (granted) {
                  val started = recorder.start()
                  if (started != null) isRecording = true else localError = "تعذر تشغيل الميكروفون"
                } else {
                  micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
              },
              modifier = Modifier.testTag("composer_record_voice_button"),
            ) {
              Icon(
                Icons.Filled.Mic,
                contentDescription = "تسجيل صوت",
                tint = if (mediaItems.size < 4) ArqAmberBright else TextMuted,
              )
            }
            if (isProcessingMedia) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = ArqAzureLight,
                strokeWidth = 2.dp,
              )
            }
          }
        } else {
          Spacer(Modifier.width(8.dp))
        }

        val canSend =
          !isSubmitting &&
            !isProcessingMedia &&
            !isRecording &&
            (subject.isNotBlank() || content.isNotBlank() || mediaItems.isNotEmpty() || quotedPost != null)

        Button(
          enabled = canSend,
          onClick = { onSubmit(subject, content, mediaItems.toList()) },
          colors = ButtonDefaults.buttonColors(containerColor = ArqAmber, contentColor = VoidBlack),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.height(48.dp).testTag("composer_submit_button"),
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = VoidBlack, strokeWidth = 2.dp)
          } else {
            Icon(Icons.AutoMirrored.Filled.Send, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(submitLabel, fontWeight = FontWeight.Bold)
          }
        }
      }

      Spacer(Modifier.height(16.dp))
    }
  }
}
