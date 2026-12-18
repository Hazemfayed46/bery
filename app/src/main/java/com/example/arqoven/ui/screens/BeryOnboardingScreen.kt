package com.example.arqoven.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BubbleChart
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arqoven.ui.components.BeryOriginalLotusLogo
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAmberContainer
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.launch

private data class OnboardingPage(
  val title: String,
  val body: String,
  val icon: ImageVector,
  val accent: Color,
)

private val beryOnboardingPages =
  listOf(
    OnboardingPage(
      title = "أهلاً بك في bery",
      body = "منصة حوار عربية أصلية تجمع بساطة المنتديات الكلاسيكية وسلاسة التطبيقات الحديثة. تظهر أبرز الردود تحت كل منشور لمتابعة النقاش فوراً.",
      icon = Icons.Outlined.AutoAwesome,
      accent = ArqAzureLight,
    ),
    OnboardingPage(
      title = "خوارزميات عرض ذكية",
      body = "تنقل بين خلاصة «لك» المخصصة، أو «المؤيدون والدائرة» لمتابعة من تؤيدهم وتصلك إشعاراتهم فقط، أو «عشوائي» للاستكشاف.",
      icon = Icons.Outlined.LocalFireDepartment,
      accent = FlameOrange,
    ),
    OnboardingPage(
      title = "مكالمات فيديو ودائرة عائمة",
      body = "تواصل بالرسائل الخاصة ومكالمات الفيديو، وفعّل الدائرة العائمة اختيارياً لتقليب المنشورات والوسائط والدردشة فوق التطبيقات الأخرى.",
      icon = Icons.Outlined.BubbleChart,
      accent = ArqAmber,
    ),
  )

@Composable
fun BeryOnboardingScreen(
  onFinish: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val pagerState = rememberPagerState(pageCount = { beryOnboardingPages.size })
  val scope = rememberCoroutineScope()
  val isLastPage = pagerState.currentPage == beryOnboardingPages.lastIndex

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(VoidBlack)
        .safeDrawingPadding()
        .padding(horizontal = 20.dp, vertical = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      BeryOriginalLotusLogo(size = 38.dp)
      TextButton(
        onClick = onFinish,
        modifier = Modifier.testTag("onboarding_skip_button"),
      ) {
        Text("تخطي", color = TextSecondary, fontSize = 14.sp)
      }
    }

    Spacer(modifier = Modifier.weight(1f))

    HorizontalPager(
      state = pagerState,
      modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
    ) { index ->
      val page = beryOnboardingPages[index]
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
      ) {
        Surface(
          color = CharcoalElevated,
          shape = CircleShape,
          modifier = Modifier.size(112.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Surface(
              color = ArqAmberContainer,
              shape = CircleShape,
              modifier = Modifier.size(80.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = if (index == 2) Icons.AutoMirrored.Outlined.Chat else page.icon,
                  contentDescription = page.title,
                  tint = page.accent,
                  modifier = Modifier.size(40.dp),
                )
              }
            }
          }
        }
        Text(
          text = page.title,
          color = TextPrimary,
          fontSize = 24.sp,
          fontWeight = FontWeight.ExtraBold,
          textAlign = TextAlign.Center,
        )
        Text(
          text = page.body,
          color = TextSecondary,
          fontSize = 15.sp,
          lineHeight = 25.sp,
          textAlign = TextAlign.Center,
        )
      }
    }

    Spacer(modifier = Modifier.weight(1f))

    // Dot indicators
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(bottom = 24.dp),
    ) {
      repeat(beryOnboardingPages.size) { i ->
        val active = pagerState.currentPage == i
        Box(
          modifier =
            Modifier
              .height(8.dp)
              .width(if (active) 26.dp else 8.dp)
              .clip(CircleShape)
              .background(if (active) ArqAmber else TextMuted.copy(alpha = 0.4f)),
        )
      }
    }

    Button(
      onClick = {
        if (isLastPage) {
          onFinish()
        } else {
          scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
        }
      },
      colors = ButtonDefaults.buttonColors(containerColor = ArqAmber, contentColor = Color.White),
      shape = RoundedCornerShape(14.dp),
      modifier =
        Modifier
          .fillMaxWidth()
          .widthIn(max = 420.dp)
          .height(52.dp)
          .testTag("onboarding_next_button"),
    ) {
      Text(
        text = if (isLastPage) "ابدأ الاستخدام" else "التالي",
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}
