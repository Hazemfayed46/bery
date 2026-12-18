package com.example.arqoven.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

private data class PolicySection(val title: String, val body: String)

private val beryPolicySections =
  listOf(
    PolicySection(
      title = "1. البيانات التي نجمعها",
      body = "عند تسجيل الدخول بحساب Google، يحفظ تطبيق bery معرّف الحساب الفريد، بريدك الإلكتروني (بشكل خاص لا يظهر للمستخدمين الآخرين)، اسم العرض الذي تختاره، وصورتك الشخصية الاختيارية. كما تُحفظ المنشورات والردود والتفاعلات وقائمة المتابعة والرسائل الخاصة والإشعارات في Firebase Firestore بأمان.",
    ),
    PolicySection(
      title = "2. الصلاحيات الاختيارية",
      body = "• الصور والوسائط: يستخدم التطبيق منتقي الصور الرسمي من أندرويد بدون طلب صلاحيات الوصول لكامل ملفات الهاتف.\n" +
        "• الميكروفون (RECORD_AUDIO) والكاميرا (CAMERA): يُستخدمان فقط عند ضغطك على زر التسجيل الصوتي أو بدء مكالمة فيديو داخل الرسائل الخاصة.\n" +
        "• الإشعارات (POST_NOTIFICATIONS): اختيارية لتنبيهك بمنشورات من تؤيّدهم (مؤيد) فقط مع عرض الوسائط، وتتيح التصفح والتحديث والدردشة والنشر من شريط الإشعارات.\n" +
        "• الدائرة العائمة (الظهور فوق التطبيقات الأخرى): معطلة افتراضياً ولا تعمل إلا بعد تفعيلك لها يدوياً لتصفح المنشورات والوسائط والدردشة بالسحب فوق التطبيقات الأخرى.",
    ),
    PolicySection(
      title = "3. حماية الهوية والإبلاغ التلقائي والحظر",
      body = "كل اسم عرض فريد عالمياً ومربوط بتشفير SHA-256، ويُسمح بتغييره مرة واحدة كل 30 يوماً مع إظهار تلميح الاسم السابق مؤقتاً. التعديل والحذف متاحان لصاحب المنشور الأصلي فقط، وعند وصول أي منشور إلى 10 بلاغات يُحذف تلقائياً، كما يمكنك الإبلاغ عن الحسابات أو حظر أي مستخدم فوراً.",
    ),
    PolicySection(
      title = "4. الإعلانات ومشاركة البيانات",
      body = "يعرض تطبيق bery إعلانات Google AdMob في مواضع غير مزعجة لدعم استمرارية الخدمة. قد تستخدم خدمات إعلانات Google معرّف الإعلانات الخاص بالجهاز وفق سياسة خصوصية Google وإعداداتك في الجهاز. لا يبيع تطبيق bery بياناتك الشخصية ولا يحقن أكواد HTML أو إطارات خارجية غير آمنة.",
    ),
    PolicySection(
      title = "5. الرسائل الخاصة والخصوصية",
      body = "المحادثات المباشرة في قسم «الرسائل» محمية بقواعد وصول صارمة تمنع أي طرف غير مشارك في المحادثة من قراءة الرسائل أو إرسالها داخلها.",
    ),
    PolicySection(
      title = "6. حقوقك والتحكم في بياناتك",
      body = "يمكنك حفظ المنشورات محلياً، وتعديل أو حذف أي منشور أو رد كتبته، وإلغاء متابعة أي حساب، وتعطيل إشعارات المتابَعين أو المتصفح السريع أو الدائرة العائمة فوراً من صفحة «حسابي». كما يمكنك إعادة عرض الشرح الترحيبي أو تسجيل الخروج ومسح الجلسة في أي لحظة.",
    ),
    PolicySection(
      title = "7. تحديثات سياسة الخصوصية",
      body = "قد نُحدّث هذه السياسة عند إضافة ميزات جديدة أو تحسين الأمان، مع الحفاظ الدائم على شفافية الصلاحيات وخصوصية المستخدم داخل منصة bery.",
    ),
  )

@Composable
fun BeryPrivacyPolicyScreen(
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(VoidBlack)
        .safeDrawingPadding(),
  ) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .widthIn(max = 760.dp)
          .align(Alignment.CenterHorizontally)
          .padding(horizontal = 6.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("privacy_back_button")) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = TextPrimary)
      }
      Column {
        Text("سياسة الخصوصية — bery", color = ArqAmber, style = MaterialTheme.typography.titleLarge)
        Text("آخر تحديث: ديسمبر 2026", color = TextMuted, style = MaterialTheme.typography.labelSmall)
      }
    }
    HorizontalDivider(color = HairlineBorder)

    LazyColumn(
      contentPadding = PaddingValues(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).align(Alignment.CenterHorizontally),
    ) {
      item(key = "intro") {
        Text(
          text = "نحترم خصوصيتك في bery ونلتزم بتوضيح كل بيانات وصلاحيات التطبيق بشفافية كاملة.",
          color = ArqAzureLight,
          fontSize = 13.sp,
          lineHeight = 20.sp,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
      }
      items(beryPolicySections, key = { it.title }) { sec ->
        Surface(
          color = ObsidianSurface,
          shape = RoundedCornerShape(6.dp),
          border = BorderStroke(1.dp, HairlineBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(sec.title, color = ArqAmber, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(sec.body, color = TextSecondary, fontSize = 13.sp, lineHeight = 21.sp)
          }
        }
      }
    }
  }
}
