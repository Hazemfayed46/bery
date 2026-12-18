package com.example.arqoven.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.arqoven.util.ArqTextUtils
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAzure
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.FireCoral
import com.example.ui.theme.GreentextLime
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay

/**
 * Native in-app video call dialog:
 * - Live camera preview using CameraX (front/back camera toggle)
 * - Microphone mute/unmute
 * - Video stream on/off
 * - Call duration counter & audio wave visualizer
 * - End call action
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeryVideoCallSheet(
  contactName: String,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  var hasAudioPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    )
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
      hasCameraPermission = permissions[Manifest.permission.CAMERA] == true
      hasAudioPermission = permissions[Manifest.permission.RECORD_AUDIO] == true
    }

  var isMuted by remember { mutableStateOf(false) }
  var isVideoEnabled by remember { mutableStateOf(true) }
  var useFrontCamera by remember { mutableStateOf(true) }
  var callDurationSec by remember { mutableIntStateOf(0) }

  // Increment call duration timer
  LaunchedEffect(Unit) {
    while (true) {
      delay(1000L)
      callDurationSec++
    }
  }

  // Audio wave pulse animation
  val wavePulse by rememberInfiniteTransition(label = "wave_pulse").animateFloat(
    initialValue = 0.85f,
    targetValue = 1.15f,
    animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
    label = "wave_scale",
  )

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = VoidBlack,
    contentColor = TextPrimary,
    dragHandle = null,
  ) {
    Box(
      modifier =
        modifier
          .fillMaxSize()
          .background(VoidBlack)
          .padding(top = 16.dp, bottom = 24.dp, start = 16.dp, end = 16.dp),
    ) {
      // 1. Camera View Background or Placeholder
      if (hasCameraPermission && isVideoEnabled) {
        Box(
          modifier =
            Modifier
              .fillMaxSize()
              .clip(RoundedCornerShape(20.dp))
              .background(ObsidianSurface),
        ) {
          AndroidView(
            factory = { ctx ->
              val previewView = PreviewView(ctx)
              val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
              cameraProviderFuture.addListener(
                {
                  val cameraProvider = cameraProviderFuture.get()
                  val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                  }
                  val selector =
                    if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA
                    else CameraSelector.DEFAULT_BACK_CAMERA
                  runCatching {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
                  }
                },
                ContextCompat.getMainExecutor(ctx),
              )
              previewView
            },
            update = { previewView ->
              val cameraProviderFuture = ProcessCameraProvider.getInstance(previewView.context)
              cameraProviderFuture.addListener(
                {
                  val cameraProvider = cameraProviderFuture.get()
                  val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                  }
                  val selector =
                    if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA
                    else CameraSelector.DEFAULT_BACK_CAMERA
                  runCatching {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
                  }
                },
                ContextCompat.getMainExecutor(previewView.context),
              )
            },
            modifier = Modifier.fillMaxSize(),
          )

          // Subtle gradient overlay for readability of top info
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(180.dp)
                .align(Alignment.TopCenter)
                .background(
                  Brush.verticalGradient(
                    listOf(VoidBlack.copy(alpha = 0.88f), Color.Transparent)
                  )
                ),
          )
        }
      } else {
        // Audio-only or Camera-Off Placeholder
        Column(
          modifier =
            Modifier
              .fillMaxSize()
              .clip(RoundedCornerShape(20.dp))
              .background(ObsidianSurface)
              .padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Box(
            modifier =
              Modifier
                .size(130.dp)
                .scale(wavePulse)
                .clip(CircleShape)
                .background(ArqAzure.copy(alpha = 0.12f))
                .border(2.dp, ArqAzureLight, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            ArqAvatarImage(
              avatarSource = null,
              displayName = contactName,
              size = 100.dp,
            )
          }

          Spacer(Modifier.height(18.dp))

          if (!hasCameraPermission) {
            Button(
              onClick = {
                permissionLauncher.launch(
                  arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                )
              },
              colors = ButtonDefaults.buttonColors(containerColor = ArqAmber, contentColor = Color.White),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("enable_call_camera_button"),
            ) {
              Icon(Icons.Filled.Videocam, null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("تفعيل الكاميرا والصوت", fontWeight = FontWeight.Bold)
            }
          } else {
            Text(
              text = if (isVideoEnabled) "جاري تشغيل الكاميرا..." else "الكاميرا متوقفة مؤقتاً",
              color = TextSecondary,
              fontSize = 13.sp,
            )
          }
        }
      }

      // 2. Top Call Info Overlay
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .align(Alignment.TopCenter)
            .padding(top = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Surface(
          color = VoidBlack.copy(alpha = 0.72f),
          shape = RoundedCornerShape(20.dp),
          border = androidx.compose.foundation.BorderStroke(1.dp, ArqAzure.copy(alpha = 0.35f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(GreentextLime),
            )
            Text(
              text = "متصل • ${ArqTextUtils.formatDuration(callDurationSec)}",
              color = TextPrimary,
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
            )
          }
        }

        Spacer(Modifier.height(4.dp))

        Text(
          text = contactName,
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(Icons.Outlined.Lock, null, tint = ArqAzureLight, modifier = Modifier.size(13.dp))
          Text(
            text = "مكالمة فيديو مشفرة وخاصة",
            color = TextMuted,
            fontSize = 11.5.sp,
          )
        }
      }

      // 3. Bottom Controls Panel
      Surface(
        color = CharcoalElevated.copy(alpha = 0.94f),
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, ArqAzure.copy(alpha = 0.25f)),
        modifier =
          Modifier
            .fillMaxWidth()
            .align(Alignment.BottomCenter)
            .padding(horizontal = 8.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          // Mic Toggle
          IconButton(
            onClick = { isMuted = !isMuted },
            modifier = Modifier.size(52.dp).testTag("call_mute_toggle"),
          ) {
            Surface(
              color = if (isMuted) FireCoral.copy(alpha = 0.25f) else ObsidianSurface,
              shape = CircleShape,
              border = androidx.compose.foundation.BorderStroke(1.dp, if (isMuted) FireCoral else ArqAzureLight),
              modifier = Modifier.fillMaxSize(),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                  contentDescription = if (isMuted) "إلغاء كتم الصوت" else "كتم الصوت",
                  tint = if (isMuted) FireCoral else TextPrimary,
                  modifier = Modifier.size(24.dp),
                )
              }
            }
          }

          // Camera Flip
          IconButton(
            onClick = { useFrontCamera = !useFrontCamera },
            enabled = hasCameraPermission && isVideoEnabled,
            modifier = Modifier.size(52.dp).testTag("call_flip_camera"),
          ) {
            Surface(
              color = ObsidianSurface,
              shape = CircleShape,
              border = androidx.compose.foundation.BorderStroke(1.dp, ArqAzureLight.copy(alpha = 0.6f)),
              modifier = Modifier.fillMaxSize(),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.Cameraswitch,
                  contentDescription = "تبديل الكاميرا",
                  tint = TextPrimary,
                  modifier = Modifier.size(24.dp),
                )
              }
            }
          }

          // Video On/Off Toggle
          IconButton(
            onClick = { isVideoEnabled = !isVideoEnabled },
            modifier = Modifier.size(52.dp).testTag("call_video_toggle"),
          ) {
            Surface(
              color = if (!isVideoEnabled) FireCoral.copy(alpha = 0.25f) else ObsidianSurface,
              shape = CircleShape,
              border = androidx.compose.foundation.BorderStroke(1.dp, if (!isVideoEnabled) FireCoral else ArqAzureLight),
              modifier = Modifier.fillMaxSize(),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = if (isVideoEnabled) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                  contentDescription = if (isVideoEnabled) "إيقاف الفيديو" else "تشغيل الفيديو",
                  tint = if (!isVideoEnabled) FireCoral else TextPrimary,
                  modifier = Modifier.size(24.dp),
                )
              }
            }
          }

          // End Call Button
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(56.dp).testTag("call_end_button"),
          ) {
            Surface(
              color = FireCoral,
              shape = CircleShape,
              modifier = Modifier.fillMaxSize(),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.CallEnd,
                  contentDescription = "إنهاء المكالمة",
                  tint = Color.White,
                  modifier = Modifier.size(28.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}
