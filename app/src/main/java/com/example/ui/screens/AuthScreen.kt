package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.onGoogleSignInClicked
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAzure
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.DangerRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
  onOpenPrivacyPolicy: () -> Unit = {},
  onWatchPromo: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isLoading by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  val pulse by rememberInfiniteTransition(label = "logo_pulse").animateFloat(
    initialValue = 0.97f,
    targetValue = 1.03f,
    animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
    label = "pulse",
  )

  val shimmer by rememberInfiniteTransition(label = "wordmark_shimmer").animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Reverse),
    label = "shimmer",
  )

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = { onAuthSuccess() },
      onUnauthenticated = {},
      scope = scope,
    )
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(VoidBlack)
        .safeDrawingPadding()
        .padding(horizontal = 24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.bery_three_feathers_logo_1797627476454),
        contentDescription = "شعار bery",
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(110.dp).scale(pulse).clip(CircleShape),
      )

      val titleBrush =
        Brush.linearGradient(
          colors = listOf(ArqAmber, ArqAzureLight, ArqAmber),
          start = Offset(shimmer * 240f - 80f, 0f),
          end = Offset(shimmer * 240f + 160f, 0f),
        )
      Text(
        text = "bery",
        style =
          TextStyle(
            brush = titleBrush,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 36.sp,
            letterSpacing = 4.sp,
          ),
      )

      Text(
        text = "منصة حوار عالمية سريعة بنقاشات مترابطة وخوارزميات مخصصة لكل بلد ورسائل مباشرة",
        color = TextSecondary,
        fontSize = 14.5.sp,
        lineHeight = 23.sp,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(10.dp))

      if (errorText != null) {
        Surface(color = CharcoalElevated, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
          Text(
            text = errorText.orEmpty(),
            color = DangerRed,
            fontSize = 12.5.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      Button(
        onClick = {
          errorText = null
          isLoading = true
          onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
              isLoading = false
              onAuthSuccess()
            },
            onAuthError = { err ->
              isLoading = false
              errorText = err
            },
            onAuthCancelled = { isLoading = false },
            scope = scope,
          )
        },
        enabled = !isLoading,
        colors = ButtonDefaults.buttonColors(containerColor = ArqAmber, contentColor = Color.White),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("google_sign_in_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(10.dp))
          Text("جاري تسجيل الدخول...", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        } else {
          Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(10.dp))
          Text("المتابعة باستخدام Google", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
        }
      }

      OutlinedButton(
        onClick = onWatchPromo,
        border = BorderStroke(1.dp, ArqAzureLight.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("auth_watch_promo_button"),
      ) {
        Icon(Icons.Outlined.Movie, contentDescription = null, tint = ArqAzureLight, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("شاهد الفيديو الإعلاني لـ bery", color = ArqAzureLight, fontWeight = FontWeight.Bold, fontSize = 14.sp)
      }

      TextButton(
        onClick = onOpenPrivacyPolicy,
        modifier = Modifier.testTag("auth_privacy_policy_button"),
      ) {
        Text("سياسة الخصوصية وشروط الاستخدام", color = ArqAzure, fontSize = 13.sp)
      }

      Text(
        text = "لا نشارك بريدك الإلكتروني مع المستخدمين الآخرين",
        color = TextMuted,
        fontSize = 11.5.sp,
        textAlign = TextAlign.Center,
      )
    }
  }
}
