package org.hackertube.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.hackertube.app.data.model.VideoFilters
import org.hackertube.app.ui.theme.LocalLiquidGlassPalette

private val SORT_OPTIONS = listOf(
  "" to "Relevance / Best first",
  "recent" to "Recently recommended",
  "date" to "Upload date (newest)",
  "old" to "Oldest first",
  "views" to "View count",
  "liked" to "Like ratio",
  "hn" to "Most recommended",
)

private val DURATION_OPTIONS = listOf(
  "" to "Any",
  "short" to "Under 4 min",
  "medium" to "4–20 min",
  "long" to "20–60 min",
  "xlong" to "Over 1 hour",
)

private val TYPE_OPTIONS = listOf(
  "" to "Any",
  "talk" to "Talk",
  "lecture" to "Lecture",
  "explainer" to "Explainer",
  "tutorial" to "Tutorial",
  "documentary" to "Documentary",
  "interview" to "Interview",
  "demo" to "Demo",
  "commentary" to "Commentary",
  "comedy" to "Comedy",
  "music" to "Music",
)

private val DATE_OPTIONS = listOf(
  "" to "Any time",
  "year" to "Past year",
  "2020s" to "2020s",
  "2010s" to "2010s",
  "2000s" to "2000s",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterBottomSheet(
  initial: VideoFilters,
  onApply: (VideoFilters) -> Unit,
  onDismiss: () -> Unit,
  isListing: Boolean = true,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var draft by remember(initial) { mutableStateOf(initial) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = LocalLiquidGlassPalette.current.glassElevated,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Filters", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        TextButton(onClick = { draft = VideoFilters() }) {
          Text("Reset all")
        }
      }

      FilterSection("Sort by") {
        val sortOpts = if (isListing) {
          SORT_OPTIONS.filterNot { it.first == "hn" }.map {
            if (it.first == "") "" to "Best first" else it
          }
        } else {
          SORT_OPTIONS
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          sortOpts.forEach { (value, label) ->
            FilterChip(
              selected = draft.sort == value,
              onClick = { draft = draft.copy(sort = value) },
              label = { Text(label) },
            )
          }
        }
      }

      FilterSection("Duration") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          DURATION_OPTIONS.forEach { (value, label) ->
            FilterChip(
              selected = draft.dur == value,
              onClick = { draft = draft.copy(dur = value) },
              label = { Text(label) },
            )
          }
        }
      }

      FilterSection("Features") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          FilterChip(
            selected = draft.gems,
            onClick = { draft = draft.copy(gems = !draft.gems) },
            label = { Text("Hidden gems (<100K views)") },
          )
          FilterChip(
            selected = draft.evergreen,
            onClick = { draft = draft.copy(evergreen = !draft.evergreen) },
            label = { Text("Evergreen only") },
          )
        }
      }

      FilterSection("Type") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          TYPE_OPTIONS.forEach { (value, label) ->
            FilterChip(
              selected = draft.type == value,
              onClick = { draft = draft.copy(type = value) },
              label = { Text(label) },
            )
          }
        }
      }

      FilterSection("Upload date") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          DATE_OPTIONS.forEach { (value, label) ->
            FilterChip(
              selected = draft.date == value,
              onClick = { draft = draft.copy(date = value) },
              label = { Text(label) },
            )
          }
        }
      }

      Spacer(Modifier.height(4.dp))
      Button(
        onClick = {
          onApply(draft)
          onDismiss()
        },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text("Apply filters")
      }
    }
  }
}

@Composable
private fun FilterSection(title: String, content: @Composable () -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Text(
      text = title,
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      fontWeight = FontWeight.SemiBold,
    )
    content()
  }
}
