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
    lifecycleScope.launch(Dispatchers.IO) {
      runCatching { MobileAds.initialize(this@MainActivity) }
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
    val postId = intent?.getStringExtra("bery_post_id")?.takeIf { it.isNotBlank() } ?: return
    val replyId = intent.getStringExtra("bery_reply_id")?.takeIf { it.isNotBlank() }
    pendingDeepLink.value = postId to replyId
  }
}
