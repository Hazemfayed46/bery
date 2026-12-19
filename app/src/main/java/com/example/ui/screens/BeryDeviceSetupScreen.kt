package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arqoven.ui.components.ArqovenCompanyBadge
import com.example.arqoven.ui.components.BeryOriginalLotusLogo
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.DangerRed
import com.example.ui.theme.GreentextBright
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

/**
 * First-launch Device Account onboarding screen (no Google Sign-In required!).
 * User enters Full Name (duplicates allowed), unique @username, optional phone/Gmail,
 * OR restores/links an account using a random transfer code + owner confirmation.
 */
@Composable
fun BeryDeviceSetupScreen(
  onCreateAccount: (fullName: String, username: String, phone: String?, email: String?, onError: (String) -> Unit) -> Unit,
  onTransferWithCode: (code: String, confirmedByOwner: Boolean, onError: (String) -> Unit) -> Unit,
  onWatchPromo: () -> Unit,
  onOpenPrivacyPolicy: () -> Unit,
  onCancelIfSecondary: (() -> Unit)? = null,
) {
  var transferMode by remember { mutableStateOf(false) }
  var fullName by remember { mutableStateOf("") }
  var username by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var transferCodeInput by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }
  var pendingConfirmCode by remember { mutableStateOf<String?>(null) }

  val fieldColors =
    OutlinedTextFieldDefaults.colors(
      focusedBorderColor = ArqAmber,
      unfocusedBorderColor = HairlineBorder,
      focusedTextColor = TextPrimary,
      unfocusedTextColor = TextPrimary,
      focusedContainerColor = ObsidianSurface,
      unfocusedContainerColor = ObsidianSurface,
      focusedLabelColor = ArqAzureLight,
      unfocusedLabelColor = TextMuted,
    )

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(VoidBlack)
        .safeDrawingPadding()
        .imePadding(),
  ) {
    Column(
      modifier =
        Modifier
          .align(Alignment.Center)
          .widthIn(max = 460.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      BeryOriginalLotusLogo(size = 86.dp)

      Text(
        text = "Bery",
        color = Color(0xFFFB7185),
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        letterSpacing = 1.5.sp,
      )

      Text(
        text = "حساب خاص بجهازك تلقائياً — بدون تسجيل دخول معقّد. اختر اسمك الكامل واسم مستخدم (@) فريد لتبدأ فوراً.",
        color = TextSecondary,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        textAlign = TextAlign.Center,
      )

      // Toggle New Device Account vs Transfer Code
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          color = if (!transferMode) ArqAmber else CharcoalElevated,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).testTag("setup_tab_new"),
          onClick = {
            transferMode = false
            errorText = null
          },
        ) {
          Box(modifier = Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
            Text(
              "حساب جديد لجهازي",
              color = if (!transferMode) Color.White else TextSecondary,
              fontWeight = FontWeight.Bold,
              fontSize = 12.5.sp,
            )
          }
        }
        Surface(
          color = if (transferMode) ArqAmber else CharcoalElevated,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).testTag("setup_tab_transfer"),
          onClick = {
            transferMode = true
            errorText = null
          },
        ) {
          Box(modifier = Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
            Text(
              "لدي رمز نقل",
              color = if (transferMode) Color.White else TextSecondary,
              fontWeight = FontWeight.Bold,
              fontSize = 12.5.sp,
            )
          }
        }
      }

      AnimatedVisibility(visible = !transferMode) {
        Surface(
          color = CharcoalElevated,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, HairlineBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = fullName,
              onValueChange = { if (it.length <= 40) fullName = it },
              label = { Text("الاسم الكامل (يمكن أن يتشابه مع الآخرين)") },
              leadingIcon = { Icon(Icons.Outlined.Person, null, tint = ArqAzureLight) },
              singleLine = true,
              colors = fieldColors,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().testTag("setup_fullname_input"),
            )

            OutlinedTextField(
              value = username,
              onValueChange = { raw ->
                username = raw.replace(" ", "").lowercase().take(20)
              },
              label = { Text("اسم المستخدم الفريد @username") },
              placeholder = { Text("مثال: ahmed_2026", color = TextMuted) },
              leadingIcon = { Icon(Icons.Outlined.AlternateEmail, null, tint = GreentextBright) },
              singleLine = true,
              colors = fieldColors,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().testTag("setup_username_input"),
            )

            OutlinedTextField(
              value = phone,
              onValueChange = { if (it.length <= 24) phone = it },
              label = { Text("رقم الهاتف (اختياري)") },
              leadingIcon = { Icon(Icons.Outlined.Phone, null, tint = TextMuted) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              singleLine = true,
              colors = fieldColors,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().testTag("setup_phone_input"),
            )

            OutlinedTextField(
              value = email,
              onValueChange = { if (it.length <= 120) email = it },
              label = { Text("البريد الإلكتروني / Gmail (اختياري)") },
              leadingIcon = { Icon(Icons.Outlined.Email, null, tint = TextMuted) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
              singleLine = true,
              colors = fieldColors,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().testTag("setup_email_input"),
            )

            Button(
              onClick = {
                errorText = null
                onCreateAccount(
                  fullName,
                  username,
                  phone.takeIf { it.isNotBlank() },
                  email.takeIf { it.isNotBlank() },
                ) { err -> errorText = err }
              },
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48), contentColor = Color.White),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(52.dp).testTag("setup_create_account_button"),
            ) {
              Text("دخول إلى Bery الآن", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
          }
        }
      }

      AnimatedVisibility(visible = transferMode) {
        Surface(
          color = CharcoalElevated,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, HairlineBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "أدخل رمز النقل العشوائي الظاهر في حسابك على الجهاز الآخر (مثال: BRY-7K9P-2MX4). لن ينتقل الحساب إلا بعد تأكيدك.",
              color = TextSecondary,
              fontSize = 12.5.sp,
              lineHeight = 19.sp,
            )
            OutlinedTextField(
              value = transferCodeInput,
              onValueChange = { transferCodeInput = it.uppercase().take(13) },
              label = { Text("رمز نقل الجهاز") },
              placeholder = { Text("BRY-XXXX-XXXX", color = TextMuted) },
              leadingIcon = { Icon(Icons.Outlined.Key, null, tint = ArqAzureLight) },
              singleLine = true,
              colors = fieldColors,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().testTag("setup_transfer_code_input"),
            )
            Button(
              onClick = {
                errorText = null
                val code = transferCodeInput.trim().uppercase()
                onTransferWithCode(code, false) { err ->
                  if (err == "CONFIRM_REQUIRED") {
                    pendingConfirmCode = code
                  } else {
                    errorText = err
                  }
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = ArqAmber, contentColor = Color.White),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("setup_transfer_submit_button"),
            ) {
              Text("التحقق من الرمز ونقل الحساب", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
            }
          }
        }
      }

      if (errorText != null) {
        Surface(
          color = DangerRed.copy(alpha = 0.14f),
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = errorText.orEmpty(),
            color = DangerRed,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      OutlinedButton(
        onClick = onWatchPromo,
        border = BorderStroke(1.dp, ArqAzureLight.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("setup_watch_promo_button"),
      ) {
        Icon(Icons.Outlined.Movie, null, tint = ArqAzureLight, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("شاهد إعلان Bery الجديد", color = ArqAzureLight, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
      }

      if (onCancelIfSecondary != null) {
        TextButton(onClick = onCancelIfSecondary) {
          Text("إلغاء والعودة", color = TextSecondary)
        }
      } else {
        TextButton(onClick = onOpenPrivacyPolicy) {
          Text("سياسة الخصوصية وشروط الاستخدام", color = TextMuted, fontSize = 12.sp)
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
      ArqovenCompanyBadge(compact = true)
    }
  }

  val confirmCode = pendingConfirmCode
  if (confirmCode != null) {
    AlertDialog(
      onDismissRequest = { pendingConfirmCode = null },
      containerColor = ObsidianSurface,
      title = { Text("تأكيد نقل الحساب", color = ArqAzureLight, fontWeight = FontWeight.Bold) },
      text = {
        Text(
          "هل تؤكد السماح بربط هذا الحساب بالرمز ($confirmCode) على هذا الجهاز؟",
          color = TextSecondary,
          fontSize = 13.sp,
          lineHeight = 20.sp,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            pendingConfirmCode = null
            onTransferWithCode(confirmCode, true) { err -> errorText = err }
          },
          colors = ButtonDefaults.buttonColors(containerColor = ArqAmber, contentColor = Color.White),
        ) {
          Text("تأكيد النقل", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingConfirmCode = null }) { Text("إلغاء", color = TextMuted) }
      },
    )
  }
}
