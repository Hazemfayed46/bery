package com.example.arqoven.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arqoven.data.BeryReportReason
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.FireCoral
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun BeryReportDialog(
  authorName: String,
  isUserReport: Boolean = false,
  onDismiss: () -> Unit,
  onSubmit: (reason: BeryReportReason, details: String) -> Unit,
) {
  var selected by remember { mutableStateOf(BeryReportReason.SPAM) }
  var details by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = {
      Text(
        text = if (isUserReport) "الإبلاغ عن $authorName" else "الإبلاغ عن منشور $authorName",
        color = FireCoral,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text =
            if (isUserReport) "اختر سبب البلاغ لمراجعة هذا الحساب:"
            else "اختر سبب البلاغ (تُحذف المنشورات تلقائياً عند 10 بلاغات):",
          color = TextSecondary,
          fontSize = 13.sp,
        )
        BeryReportReason.entries.forEach { reason ->
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clickable { selected = reason }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = selected == reason,
              onClick = { selected = reason },
              colors = RadioButtonDefaults.colors(selectedColor = ArqAmber, unselectedColor = TextMuted),
            )
            Text(reason.label, color = TextPrimary, fontSize = 13.sp)
          }
        }
        OutlinedTextField(
          value = details,
          onValueChange = { if (it.length <= 400) details = it },
          label = { Text("تفاصيل إضافية (اختياري)") },
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = ArqAmber,
              unfocusedBorderColor = HairlineBorder,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
            ),
          shape = RoundedCornerShape(10.dp),
          maxLines = 3,
          modifier = Modifier.fillMaxWidth().testTag("report_details_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSubmit(selected, details) },
        colors = ButtonDefaults.buttonColors(containerColor = FireCoral, contentColor = Color.White),
        modifier = Modifier.testTag("submit_report_button"),
      ) {
        Text("إرسال البلاغ", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("إلغاء", color = ArqAzureLight)
      }
    },
  )
}
