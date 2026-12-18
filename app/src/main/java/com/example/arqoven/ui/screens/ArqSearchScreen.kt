package com.example.arqoven.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.arqoven.data.ArqPost
import com.example.arqoven.data.ArqSearchField
import com.example.arqoven.data.ArqSearchFilters
import com.example.arqoven.data.ArqSearchOrder
import com.example.arqoven.data.ArqSearchType
import com.example.arqoven.ui.components.ArqPostCard
import com.example.ui.theme.ArqAmber
import com.example.ui.theme.ArqAmberBright
import com.example.ui.theme.ArqAmberContainer
import com.example.ui.theme.ArqAzure
import com.example.ui.theme.ArqAzureContainer
import com.example.ui.theme.ArqAzureLight
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun ArqSearchScreen(
  filters: ArqSearchFilters,
  results: List<ArqPost>,
  currentUserId: String,
  readingScale: Float,
  onUpdateFilters: ((ArqSearchFilters) -> ArqSearchFilters) -> Unit,
  onOpenThread: (String) -> Unit,
  onToggleReaction: (ArqPost) -> Unit,
  onToggleSubscribe: (targetUid: String, targetName: String, currentlySubscribed: Boolean) -> Unit,
  onQuotePost: (ArqPost) -> Unit,
  onEditPost: (ArqPost) -> Unit,
  onDeletePost: (ArqPost) -> Unit,
  onAuthorClick: (String) -> Unit,
  onImageClick: (ArqPost, Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showFilters by remember { mutableStateOf(false) }

  Box(modifier = modifier.fillMaxSize().background(VoidBlack)) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .widthIn(max = 760.dp)
          .align(Alignment.TopCenter),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = filters.query,
          onValueChange = { q -> onUpdateFilters { it.copy(query = q) } },
          placeholder = { Text("ابحث في المنشورات والردود والأسماء...", color = TextMuted) },
          leadingIcon = { Icon(Icons.Outlined.Search, null, tint = ArqAzureLight) },
          trailingIcon = {
            if (filters.query.isNotEmpty()) {
              IconButton(onClick = { onUpdateFilters { it.copy(query = "") } }) {
                Icon(Icons.Filled.Close, contentDescription = "مسح البحث", tint = TextSecondary)
              }
            }
          },
          singleLine = true,
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = ArqAmber,
              unfocusedBorderColor = HairlineBorder,
              focusedContainerColor = CharcoalElevated,
              unfocusedContainerColor = CharcoalElevated,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
              cursorColor = ArqAmber,
            ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).testTag("search_input"),
        )
        Surface(
          color = if (showFilters) ArqAmberContainer else CharcoalElevated,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, if (showFilters) ArqAmber else HairlineBorder),
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .clickable { showFilters = !showFilters }
              .testTag("search_filters_toggle"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Tune,
            contentDescription = "تصفية البحث",
            tint = if (showFilters) ArqAmberBright else TextSecondary,
            modifier = Modifier.padding(14.dp).size(22.dp),
          )
        }
      }

      AnimatedVisibility(visible = showFilters) {
        Surface(
          color = ObsidianSurface,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, HairlineBorder),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            FilterRow(
              label = "النوع:",
              content = {
                ArqSearchType.entries.forEach { t ->
                  MiniChip(
                    label = t.label,
                    selected = filters.type == t,
                    onClick = { onUpdateFilters { it.copy(type = t) } },
                  )
                }
              },
            )
            FilterRow(
              label = "المجال:",
              content = {
                ArqSearchField.entries.forEach { f ->
                  MiniChip(
                    label = f.label,
                    selected = filters.field == f,
                    onClick = { onUpdateFilters { it.copy(field = f) } },
                  )
                }
              },
            )
            FilterRow(
              label = "الترتيب:",
              content = {
                ArqSearchOrder.entries.forEach { o ->
                  MiniChip(
                    label = o.label,
                    selected = filters.order == o,
                    onClick = { onUpdateFilters { it.copy(order = o) } },
                  )
                }
              },
            )
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              MiniChip(
                label = "بوسائط فقط",
                selected = filters.hasMediaOnly,
                onClick = { onUpdateFilters { it.copy(hasMediaOnly = !it.hasMediaOnly) } },
                leadingIcon = { Icon(Icons.Outlined.Image, null, modifier = Modifier.size(14.dp), tint = if (filters.hasMediaOnly) ArqAzureLight else TextSecondary) },
              )
              MiniChip(
                label = "تفاعل +1",
                selected = filters.minReactions >= 1,
                onClick = { onUpdateFilters { it.copy(minReactions = if (it.minReactions >= 1) 0 else 1) } },
              )
              MiniChip(
                label = "تفاعل +5",
                selected = filters.minReactions >= 5,
                onClick = { onUpdateFilters { it.copy(minReactions = if (it.minReactions >= 5) 0 else 5) } },
              )
            }
          }
        }
      }

      Text(
        text = "${results.size} نتيجة مطابقة",
        color = TextMuted,
        style = MaterialTheme.typography.labelSmall,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
      )

      if (results.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Search, null, tint = TextMuted, modifier = Modifier.size(48.dp))
            Text("لا توجد نتائج مطابقة", color = TextSecondary, style = MaterialTheme.typography.titleMedium)
            Text("جرّب كلمات أقصر — البحث يدعم الأخطاء الإملائية العربية!", color = TextMuted, style = MaterialTheme.typography.bodySmall)
          }
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxSize().testTag("search_results_list"),
        ) {
          items(results, key = { it.id }) { post ->
            ArqPostCard(
              post = post,
              currentUserId = currentUserId,
              readingScale = readingScale,
              onOpenThread = { onOpenThread(post.parentId ?: post.id) },
              onToggleReaction = onToggleReaction,
              onToggleSubscribe = onToggleSubscribe,
              onQuotePost = onQuotePost,
              onEditPost = onEditPost,
              onDeletePost = onDeletePost,
              onAuthorClick = onAuthorClick,
              onImageClick = onImageClick,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FilterRow(
  label: String,
  content: @Composable () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(label, color = TextSecondary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    content()
  }
}

@Composable
private fun MiniChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  leadingIcon: @Composable (() -> Unit)? = null,
) {
  Surface(
    color = if (selected) ArqAzureContainer else CharcoalElevated,
    shape = RoundedCornerShape(9.dp),
    border = BorderStroke(1.dp, if (selected) ArqAzure else HairlineBorder),
    modifier = Modifier.minimumInteractiveComponentSize().clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      leadingIcon?.invoke()
      Text(
        text = label,
        color = if (selected) ArqAzureLight else TextSecondary,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
      )
    }
  }
}
