package org.hackertube.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.hackertube.app.data.HackerTubeRepository
import org.hackertube.app.data.model.BrowseArea
import org.hackertube.app.ui.theme.HackerOrange

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TopicOnboardingSheet(
  repository: HackerTubeRepository,
  initialSelected: List<String>,
  onSave: (List<String>) -> Unit,
  onSkip: () -> Unit,
) {
  var areas by remember { mutableStateOf<List<BrowseArea>>(emptyList()) }
  var isLoading by remember { mutableStateOf(true) }
  var selectedIds by remember(initialSelected) { mutableStateOf(initialSelected.toSet()) }

  LaunchedEffect(Unit) {
    isLoading = true
    runCatching { repository.getBrowse() }
      .onSuccess { list -> areas = list }
    isLoading = false
  }

  ModalBottomSheet(
    onDismissRequest = onSkip,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
    ) {
      Text(
        text = "What do you want to learn?",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = "Pick a few topics to tailor your For You feed. Stored only on your device — zero sign-in.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.height(14.dp))

      when {
        isLoading -> {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(140.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(color = HackerOrange, modifier = Modifier.size(28.dp))
          }
        }
        areas.isEmpty() -> {
          Text(
            text = "Could not load topic list right now. You can personalize topics anytime in Settings.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
          )
        }
        else -> {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 300.dp)
              .verticalScroll(rememberScrollState()),
          ) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              areas.forEach { area ->
                val selected = area.id in selectedIds
                LiquidGlassChip(
                  label = area.name,
                  selected = selected,
                  leadingIcon = if (selected) {
                    {
                      Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = HackerOrange,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  } else {
                    null
                  },
                  onClick = {
                    selectedIds = if (selected) {
                      selectedIds - area.id
                    } else {
                      selectedIds + area.id
                    }
                  },
                )
              }
            }
          }
        }
      }

      Spacer(Modifier.height(18.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TextButton(onClick = onSkip) {
          Text("Skip")
        }
        Button(
          onClick = { onSave(selectedIds.toList()) },
          enabled = selectedIds.isNotEmpty() || areas.isEmpty(),
          shape = RoundedCornerShape(50),
          colors = ButtonDefaults.buttonColors(
            containerColor = HackerOrange,
            contentColor = Color.White,
          ),
        ) {
          val label = if (selectedIds.isEmpty()) "Continue" else "Personalize feed (${selectedIds.size})"
          Text(label)
        }
      }
    }
  }
}
