package org.hackertube.app.ui.playlists

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import kotlinx.coroutines.launch
import org.hackertube.app.data.HackerTubeRepository
import org.hackertube.app.data.model.PlaylistSummary
import org.hackertube.app.ui.common.formatPlaylistDuration
import org.hackertube.app.ui.common.thumbnailUrls
import org.hackertube.app.ui.theme.LocalLiquidGlassPalette
import org.hackertube.app.ui.theme.liquidBounceClick
import org.hackertube.app.ui.theme.liquidGlass

@Composable
fun PlaylistsScreen(
  repository: HackerTubeRepository,
  onOpenPlaylist: (PlaylistSummary) -> Unit,
  modifier: Modifier = Modifier,
  topContentPadding: Dp = 0.dp,
  bottomContentPadding: Dp = 0.dp,
) {
  val library by repository.libraryState.collectAsState()
  val palette = LocalLiquidGlassPalette.current
  val scope = rememberCoroutineScope()
  var playlists by remember { mutableStateOf<List<PlaylistSummary>>(emptyList()) }
  var isLoading by remember { mutableStateOf(true) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  fun load() {
    scope.launch {
      isLoading = true
      errorMsg = null
      runCatching { repository.getPlaylists() }
        .onSuccess { playlists = it }
        .onFailure { errorMsg = it.message ?: "Failed to load playlists" }
      isLoading = false
    }
  }

  LaunchedEffect(Unit) { load() }

  if (isLoading && playlists.isEmpty()) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator()
    }
    return
  }

  if (errorMsg != null && playlists.isEmpty()) {
    Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
      Column(
        modifier = Modifier
          .liquidGlass(palette = palette, shape = RoundedCornerShape(24.dp), elevated = true)
          .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text("Failed to load playlists", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Button(onClick = ::load) { Text("Retry") }
      }
    }
    return
  }

  val startPlaylists = remember(playlists) { playlists.filter { (it.tier ?: "deep") == "start" } }
  val deepPlaylists = remember(playlists) { playlists.filter { (it.tier ?: "deep") != "start" } }
  val useFrames = library.settings.useVideoFrames

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topContentPadding + 8.dp, bottom = bottomContentPadding + 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item(key = "pl-header", contentType = "header") {
      Column(modifier = Modifier.padding(horizontal = 4.dp)) {
        Text("Curated Playlists", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Deliberately ordered lists built from what Hacker News keeps recommending.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (startPlaylists.isNotEmpty()) {
      item(key = "tier-start", contentType = "tier_header") {
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
          Text("Start here", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            "Broad, essential lists for your first visit.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      items(startPlaylists, key = { it.slug }, contentType = { "playlist_card" }) { pl ->
        PlaylistSummaryCard(
          playlist = pl,
          useFrames = useFrames,
          onClick = { onOpenPlaylist(pl) },
        )
      }
    }

    if (deepPlaylists.isNotEmpty()) {
      item(key = "tier-deep", contentType = "tier_header") {
        Column(modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp)) {
          Text("Deep dives", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            "One obsession each, for when you want to go down a rabbit hole.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      items(deepPlaylists, key = { it.slug }, contentType = { "playlist_card" }) { pl ->
        PlaylistSummaryCard(
          playlist = pl,
          useFrames = useFrames,
          onClick = { onOpenPlaylist(pl) },
        )
      }
    }
  }
}

@Composable
fun PlaylistSummaryCard(
  playlist: PlaylistSummary,
  useFrames: Boolean,
  onClick: () -> Unit,
) {
  val palette = LocalLiquidGlassPalette.current
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .liquidBounceClick(pressedScale = 0.982f, onClick = onClick)
      .liquidGlass(palette = palette, shape = RoundedCornerShape(22.dp))
      .padding(10.dp),
  ) {
    PlaylistMosaicCover(
      vids = playlist.cover,
      useFrames = useFrames,
      badgeText = "${playlist.count} videos · ${formatPlaylistDuration(playlist.minutes)}",
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(10.dp))
    Text(
      text = playlist.title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.SemiBold,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 4.dp),
    )
    Spacer(Modifier.height(3.dp))
    Text(
      text = playlist.pitch,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 3,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp),
    )
  }
}

@Composable
fun PlaylistMosaicCover(
  vids: List<String>,
  useFrames: Boolean,
  badgeText: String,
  modifier: Modifier = Modifier,
) {
  val four = remember(vids) {
    when {
      vids.isEmpty() -> emptyList()
      vids.size >= 4 -> vids.take(4)
      else -> List(4) { vids[it % vids.size] }
    }
  }

  Box(
    modifier = modifier
      .aspectRatio(16f / 9f)
      .clip(RoundedCornerShape(15.dp))
      .background(MaterialTheme.colorScheme.surfaceVariant),
  ) {
    if (four.isNotEmpty()) {
      Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
          MosaicCell(four[0], useFrames, Modifier.weight(1f).fillMaxSize())
          MosaicCell(four[1], useFrames, Modifier.weight(1f).fillMaxSize())
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
          MosaicCell(four[2], useFrames, Modifier.weight(1f).fillMaxSize())
          MosaicCell(four[3], useFrames, Modifier.weight(1f).fillMaxSize())
        }
      }
    }

    if (badgeText.isNotEmpty()) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.Black.copy(alpha = 0.72f),
        contentColor = Color.White,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(8.dp),
      ) {
        Text(
          text = badgeText,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }
  }
}

@Composable
private fun MosaicCell(vid: String, useFrames: Boolean, modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val (primaryUrl, fallbackUrl) = remember(vid, useFrames) { thumbnailUrls(vid, useFrames) }
  var useFallback by remember(vid, useFrames) { mutableStateOf(false) }
  val activeUrl = if (useFallback) fallbackUrl else primaryUrl
  val request = remember(activeUrl) {
    ImageRequest.Builder(context)
      .data(activeUrl)
      .size(320, 180)
      .precision(Precision.INEXACT)
      .build()
  }
  AsyncImage(
    model = request,
    contentDescription = null,
    contentScale = ContentScale.Crop,
    onError = { if (!useFallback && primaryUrl != fallbackUrl) useFallback = true },
    modifier = modifier,
  )
}
