package com.example.arqoven.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

// Official Google AdMob test banner unit ID (safe for testing & Google Play review before swapping live ID)
const val BERY_TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"

/**
 * Non-intrusive Google AdMob banner slot designed for appropriate feed intervals & settings footer.
 * Falls back cleanly in previews/offline/unit-test environments without crashing.
 */
@Composable
fun BeryAdBanner(
  adUnitId: String = BERY_TEST_BANNER_AD_UNIT_ID,
  modifier: Modifier = Modifier,
) {
  val inPreview = LocalInspectionMode.current
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(CharcoalElevated)
        .testTag("bery_ad_banner"),
    contentAlignment = Alignment.Center,
  ) {
    if (inPreview) {
      Row(
        modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("إعلان", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text("مساحة إعلانات Google", color = TextSecondary, fontSize = 12.sp)
      }
    } else {
      AndroidView(
        factory = { ctx ->
          runCatching {
            AdView(ctx).apply {
              setAdSize(AdSize.BANNER)
              this.adUnitId = adUnitId
              adListener =
                object : com.google.android.gms.ads.AdListener() {
                  override fun onAdFailedToLoad(error: com.google.android.gms.ads.LoadAdError) {
                    visibility = android.view.View.GONE
                  }
                }
              loadAd(AdRequest.Builder().build())
            }
          }.getOrElse {
            android.widget.TextView(ctx).apply {
              text = "إعلان - مساحة Google Ads"
              setTextColor(android.graphics.Color.parseColor("#64748B"))
              textSize = 12f
              gravity = android.view.Gravity.CENTER
              setPadding(16, 20, 16, 20)
            }
          }
        },
        onRelease = { view ->
          if (view is AdView) {
            runCatching { view.destroy() }
          }
        },
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}
