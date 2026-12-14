package org.hackertube.app.ui.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.hackertube.app.data.HackerTubeRepository
import org.hackertube.app.data.model.BrowseArea
import org.hackertube.app.data.model.VideoFilters
import org.hackertube.app.ui.theme.HackerOrange
import org.hackertube.app.ui.theme.LocalLiquidGlassPalette
import org.hackertube.app.ui.theme.liquidBounceClick
import org.hackertube.app.ui.theme.liquidGlass

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
  repository: HackerTubeRepository,
  onOpenBrowse: (title: String, areaId: String, catId: String, filters: VideoFilters) -> Unit,
  modifier: Modifier = Modifier,
  topContentPadding: Dp = 0.dp,
  bottomContentPadding: Dp = 0.dp,
) {
  val palette = LocalLiquidGlassPalette.current
  val scope = rememberCoroutineScope()
  var areas by remember { mutableStateOf<List<BrowseArea>>(emptyList()) }
  var isLoading by remember { mutableStateOf(true) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  fun load() {
    scope.launch {
      isLoading = true
      errorMsg = null
      runCatching { repository.getBrowse() }
        .onSuccess { areas = it }
        .onFailure { errorMsg = it.message ?: "Failed to load categories" }
      isLoading = false
    }
  }

  LaunchedEffect(Unit) { load() }

  if (isLoading && areas.isEmpty()) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator()
    }
    return
  }

  if (errorMsg != null && areas.isEmpty()) {
    Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
      Column(
        modifier = Modifier
          .liquidGlass(palette = palette, shape = RoundedCornerShape(24.dp), elevated = true)
          .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text("Failed to load topics", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Button(onClick = ::load) { Text("Retry") }
      }
    }
    return
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topContentPadding + 8.dp, bottom = bottomContentPadding + 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "quick-grid", contentType = "quick_grid") {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          QuickTile(
            title = "Longs (>1 hr)",
            subtitle = "The opposite of Shorts",
            icon = Icons.Outlined.Schedule,
            onClick = { onOpenBrowse("Longs", "", "", VideoFilters(dur = "xlong")) },
            modifier = Modifier.weight(1f),
          )
          QuickTile(
            title = "Hidden Gems",
            subtitle = "HN loves, <100K views",
            icon = Icons.Outlined.AutoAwesome,
            onClick = { onOpenBrowse("Hidden gems", "", "", VideoFilters(gems = true)) },
            modifier = Modifier.weight(1f),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          QuickTile(
            title = "Recently Rec'd",
            subtitle = "Fresh HN threads",
            icon = Icons.AutoMirrored.Outlined.TrendingUp,
            onClick = { onOpenBrowse("Recently recommended", "", "", VideoFilters(sort = "recent")) },
            modifier = Modifier.weight(1f),
          )
          QuickTile(
            title = "Evergreen",
            subtitle = "Timeless talks",
            icon = Icons.Outlined.HistoryEdu,
            onClick = { onOpenBrowse("Evergreen talks", "", "", VideoFilters(evergreen = true)) },
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .liquidBounceClick { onOpenBrowse("All videos", "", "", VideoFilters()) }
            .liquidGlass(palette = palette, shape = RoundedCornerShape(18.dp))
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(Icons.Outlined.Explore, contentDescription = null, tint = HackerOrange)
            Spacer(Modifier.width(12.dp))
            Column {
              Text("Browse all videos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              Text(
                "Filter by type, duration, upload era & sort order",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
      }
    }

    item(key = "topics-header", contentType = "header") {
      Text(
        text = "Topics (${areas.size} areas)",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
      )
    }

    items(areas, key = { it.id }, contentType = { "area_card" }) { area ->
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .liquidGlass(palette = palette, shape = RoundedCornerShape(22.dp))
          .padding(14.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenBrowse(area.name, area.id, "", VideoFilters()) }
            .padding(bottom = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = area.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "${area.count}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
              Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val chipBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.74f)
          val chipShape = RoundedCornerShape(10.dp)
          area.categories.forEach { cat ->
            Box(
              modifier = Modifier
                .clip(chipShape)
                .background(chipBg)
                .clickable {
                  onOpenBrowse(cat.name, area.id, cat.id, VideoFilters())
                }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
              Text(
                text = "${cat.name} (${cat.count})",
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QuickTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalLiquidGlassPalette.current
  Row(
    modifier = modifier
      .liquidBounceClick(onClick = onClick)
      .liquidGlass(palette = palette, shape = RoundedCornerShape(18.dp))
      .padding(12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = HackerOrange,
      modifier = Modifier.size(22.dp),
    )
    Spacer(Modifier.width(10.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
  }
}
