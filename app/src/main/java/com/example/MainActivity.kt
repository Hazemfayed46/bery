package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.lifecycleScope
import com.example.ui.VoidBoardApp
import com.example.ui.VoidBoardContainer
import com.example.ui.theme.VoidBoardTheme
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

  private val appContainer: VoidBoardContainer by lazy { VoidBoardContainer(applicationContext) }
  private val pendingDeepLink = mutableStateOf<Pair<String, String?>?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    extractDeepLink(intent)
    val appCtx = applicationContext
    lifecycleScope.launch(Dispatchers.IO) {
      runCatching { MobileAds.initialize(appCtx) }
    }
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )
    setContent {
      VoidBoardTheme {
        VoidBoardApp(
          container = appContainer,
          deepLink = pendingDeepLink.value,
          onDeepLinkConsumed = { pendingDeepLink.value = null },
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    extractDeepLink(intent)
  }

  private fun extractDeepLink(intent: Intent?) {
    val extraPostId = intent?.getStringExtra("bery_post_id")?.takeIf { it.isNotBlank() }
    if (extraPostId != null) {
      val replyId = intent.getStringExtra("bery_reply_id")?.takeIf { it.isNotBlank() }
      pendingDeepLink.value = "post:$extraPostId" to replyId
      return
    }
    val data = intent?.data ?: return
    val userQuery = data.getQueryParameter("user")?.takeIf { it.isNotBlank() }
    if (userQuery != null) {
      pendingDeepLink.value = "profile:$userQuery" to null
      return
    }
    val postQuery = data.getQueryParameter("post")?.takeIf { it.isNotBlank() }
    if (postQuery != null) {
      pendingDeepLink.value = "post:$postQuery" to null
      return
    }
    if (data.scheme == "bery") {
      val seg = data.lastPathSegment?.takeIf { it.isNotBlank() } ?: return
      when (data.host) {
        "profile" -> pendingDeepLink.value = "profile:$seg" to null
        "post" -> pendingDeepLink.value = "post:$seg" to null
      }
    }
  }
}
