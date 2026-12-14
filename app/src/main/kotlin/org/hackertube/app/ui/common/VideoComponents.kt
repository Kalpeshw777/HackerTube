package org.hackertube.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import org.hackertube.app.data.model.CustomPlaylist
import org.hackertube.app.data.model.LocalLibraryState
import org.hackertube.app.data.model.VideoItem
import org.hackertube.app.ui.theme.HackerOrange
import org.hackertube.app.ui.theme.LocalLiquidGlassPalette
import org.hackertube.app.ui.theme.liquidBounceClick
import org.hackertube.app.ui.theme.liquidGlass

private val ChipPillShape = RoundedCornerShape(50)
private val VideoCardShape = RoundedCornerShape(24.dp)
private val VideoRowShape = RoundedCornerShape(20.dp)
private val BadgePillShape = RoundedCornerShape(8.dp)

@Composable
fun LiquidGlassChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  leadingIcon: (@Composable () -> Unit)? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
) {
  val palette = LocalLiquidGlassPalette.current
  val tint = if (selected) HackerOrange.copy(alpha = if (palette.isDark) 0.30f else 0.16f) else null

  Row(
    modifier = modifier
      .height(36.dp)
      .liquidBounceClick(onClick = onClick)
      .liquidGlass(palette = palette, shape = ChipPillShape, activeTint = tint)
      .padding(horizontal = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    leadingIcon?.invoke()
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      color = if (selected) HackerOrange else MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
    )
    trailingIcon?.invoke()
  }
}

@Composable
fun VideoThumbnail(
  vid: String,
  durationS: Int,
  useFrames: Boolean,
  isWatchLater: Boolean,
  onToggleWatchLater: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 16.dp,
  showWatchLaterOverlay: Boolean = true,
  decodeWidthPx: Int = 640,
  decodeHeightPx: Int = 360,
) {
  val context = LocalContext.current
  val (primaryUrl, fallbackUrl) = remember(vid, useFrames) { thumbnailUrls(vid, useFrames) }
  var useFallback by remember(vid, useFrames) { mutableStateOf(false) }
  val activeUrl = if (useFallback) fallbackUrl else primaryUrl

  val imageRequest = remember(activeUrl, decodeWidthPx, decodeHeightPx) {
    ImageRequest.Builder(context)
      .data(activeUrl)
      .size(decodeWidthPx, decodeHeightPx)
      .precision(Precision.INEXACT)
      .build()
  }

  val durText = remember(durationS) { formatDuration(durationS) }

  Box(
    modifier = modifier
      .aspectRatio(16f / 9f)
      .clip(RoundedCornerShape(cornerRadius))
      .background(MaterialTheme.colorScheme.surfaceVariant),
  ) {
    AsyncImage(
      model = imageRequest,
      contentDescription = null,
      contentScale = ContentScale.Crop,
      onError = { if (!useFallback && primaryUrl != fallbackUrl) useFallback = true },
      modifier = Modifier.fillMaxSize(),
    )

    if (showWatchLaterOverlay && onToggleWatchLater != null) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(8.dp)
          .size(32.dp)
          .clip(CircleShape)
          .background(Color.Black.copy(alpha = 0.56f))
          .clickable(onClick = onToggleWatchLater),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isWatchLater) Icons.Filled.Check else Icons.Outlined.WatchLater,
          contentDescription = if (isWatchLater) "Remove from Watch later" else "Watch later",
          tint = if (isWatchLater) HackerOrange else Color.White,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    if (durText.isNotEmpty()) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(8.dp)
          .background(Color.Black.copy(alpha = 0.70f), BadgePillShape)
          .padding(horizontal = 7.dp, vertical = 3.dp),
      ) {
        Text(
          text = durText,
          style = MaterialTheme.typography.labelSmall,
          color = Color.White,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

@Composable
fun ChannelAvatar(
  channel: String,
  modifier: Modifier = Modifier,
  size: Dp = 36.dp,
) {
  val bg = remember(channel) { channelAvatarColor(channel) }
  val initial = remember(channel) { channelInitial(channel) }
  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(bg),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = initial,
      color = Color.White,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
fun VideoCard(
  video: VideoItem,
  useFrames: Boolean,
  isWatchLater: Boolean,
  isLiked: Boolean,
  isSaved: Boolean,
  onClick: () -> Unit,
  onToggleWatchLater: () -> Unit,
  onMoreClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalLiquidGlassPalette.current
  val metaLine = remember(video.vid, video.channel, video.views, video.published) {
    listOf(video.channel, formatViews(video.views), formatAgo(video.published))
      .filter { it.isNotEmpty() }
      .joinToString(" • ")
  }
  val badgeText = remember(video.vid, video.reason, video.hn.recommenders) {
    video.reason ?: video.hn.takeIf { it.recommenders > 0 }?.let {
      "${it.recommenders} HN recommender${if (it.recommenders == 1) "" else "s"}"
    }
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 7.dp)
      .liquidBounceClick(pressedScale = 0.982f, onClick = onClick)
      .liquidGlass(palette = palette, shape = VideoCardShape)
      .padding(10.dp),
  ) {
    VideoThumbnail(
      vid = video.vid,
      durationS = video.durationS,
      useFrames = useFrames,
      isWatchLater = isWatchLater,
      onToggleWatchLater = onToggleWatchLater,
      cornerRadius = 15.dp,
      decodeWidthPx = 640,
      decodeHeightPx = 360,
      modifier = Modifier.fillMaxWidth(),
    )

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 4.dp, end = 0.dp, top = 10.dp, bottom = 2.dp),
      verticalAlignment = Alignment.Top,
    ) {
      ChannelAvatar(channel = video.channel, size = 38.dp)
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = video.title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Text(
          text = metaLine,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (!badgeText.isNullOrBlank() || isLiked || isSaved) {
          Spacer(Modifier.height(7.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (!badgeText.isNullOrBlank()) {
              Box(
                modifier = Modifier
                  .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f), BadgePillShape)
                  .padding(horizontal = 8.dp, vertical = 3.dp),
              ) {
                Text(
                  text = badgeText,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            if (isLiked) {
              Icon(
                imageVector = Icons.Filled.ThumbUp,
                contentDescription = "Liked",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(14.dp),
              )
            }
            if (isSaved) {
              Icon(
                imageVector = Icons.Filled.Bookmark,
                contentDescription = "Saved",
                tint = HackerOrange,
                modifier = Modifier.size(14.dp),
              )
            }
          }
        }
      }
      IconButton(onClick = onMoreClick) {
        Icon(
          imageVector = Icons.Default.MoreVert,
          contentDescription = "More options",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun VideoRowCard(
  video: VideoItem,
  useFrames: Boolean,
  isWatchLater: Boolean,
  onClick: () -> Unit,
  onToggleWatchLater: () -> Unit,
  onMoreClick: () -> Unit,
  modifier: Modifier = Modifier,
  indexNumber: Int? = null,
  extraLine: String? = null,
) {
  val palette = LocalLiquidGlassPalette.current
  val sub = remember(video.vid, video.views, video.published) { formatVideoSubtitle(video) }

  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 5.dp)
      .liquidBounceClick(pressedScale = 0.985f, onClick = onClick)
      .liquidGlass(palette = palette, shape = VideoRowShape)
      .padding(8.dp),
    verticalAlignment = Alignment.Top,
  ) {
    if (indexNumber != null) {
      Text(
        text = indexNumber.toString(),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
          .width(24.dp)
          .padding(top = 6.dp, start = 4.dp),
      )
    }

    VideoThumbnail(
      vid = video.vid,
      durationS = video.durationS,
      useFrames = useFrames,
      isWatchLater = isWatchLater,
      onToggleWatchLater = onToggleWatchLater,
      cornerRadius = 11.dp,
      decodeWidthPx = 320,
      decodeHeightPx = 180,
      modifier = Modifier.width(148.dp),
    )

    Spacer(Modifier.width(10.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = video.title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(3.dp))
      Text(
        text = video.channel,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (sub.isNotEmpty()) {
        Text(
          text = sub,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (!video.via.isNullOrBlank()) {
        Spacer(Modifier.height(4.dp))
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        ) {
          Text(
            text = "Topic · ${video.via}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }
      if (!extraLine.isNullOrBlank()) {
        Spacer(Modifier.height(4.dp))
        Text(
          text = extraLine,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    IconButton(
      onClick = onMoreClick,
      modifier = Modifier.size(30.dp),
    ) {
      Icon(
        imageVector = Icons.Default.MoreVert,
        contentDescription = "More options",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoActionSheet(
  video: VideoItem,
  library: LocalLibraryState,
  onDismiss: () -> Unit,
  onToggleLike: () -> Unit,
  onToggleDislike: () -> Unit,
  onToggleWatchLater: () -> Unit,
  onToggleSaved: () -> Unit,
  onOpenSaveToPlaylist: () -> Unit,
  onToggleSubscribe: () -> Unit,
  onRemoveFromHistory: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val isLiked = video.vid in library.likedSet
  val isDisliked = video.vid in library.dislikedSet
  val isLater = video.vid in library.watchLaterSet
  val isSaved = video.vid in library.savedSet
  val isSubscribed = video.channel in library.subscribedSet

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = LocalLiquidGlassPalette.current.glassElevated,
  ) {
    Column(modifier = Modifier.padding(bottom = 24.dp)) {
      Text(
        text = video.title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      ListItem(
        headlineContent = { Text(if (isLater) "Remove from Watch later" else "Save to Watch later") },
        leadingContent = {
          Icon(
            imageVector = if (isLater) Icons.Filled.WatchLater else Icons.Outlined.WatchLater,
            contentDescription = null,
          )
        },
        modifier = Modifier.clickable {
          onToggleWatchLater()
          onDismiss()
        },
      )
      ListItem(
        headlineContent = { Text(if (isSaved) "Remove from Saved" else "Save to Saved videos") },
        leadingContent = {
          Icon(
            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
            contentDescription = null,
          )
        },
        modifier = Modifier.clickable {
          onToggleSaved()
          onDismiss()
        },
      )
      ListItem(
        headlineContent = { Text("Save to playlist…") },
        leadingContent = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null) },
        modifier = Modifier.clickable {
          onDismiss()
          onOpenSaveToPlaylist()
        },
      )
      ListItem(
        headlineContent = { Text(if (isLiked) "Remove Like" else "Like video") },
        leadingContent = {
          Icon(
            imageVector = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
            contentDescription = null,
          )
        },
        modifier = Modifier.clickable {
          onToggleLike()
          onDismiss()
        },
      )
      ListItem(
        headlineContent = { Text(if (isDisliked) "Remove Dislike" else "Dislike video") },
        leadingContent = {
          Icon(
            imageVector = if (isDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
            contentDescription = null,
          )
        },
        modifier = Modifier.clickable {
          onToggleDislike()
          onDismiss()
        },
      )
      if (video.channel.isNotBlank()) {
        ListItem(
          headlineContent = {
            Text(if (isSubscribed) "Unfollow ${video.channel}" else "Follow ${video.channel}")
          },
          leadingContent = { Icon(Icons.Outlined.Subscriptions, contentDescription = null) },
          modifier = Modifier.clickable {
            onToggleSubscribe()
            onDismiss()
          },
        )
      }
      if (onRemoveFromHistory != null) {
        ListItem(
          headlineContent = { Text("Remove from watch history") },
          leadingContent = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
          modifier = Modifier.clickable {
            onRemoveFromHistory()
            onDismiss()
          },
        )
      }
      ListItem(
        headlineContent = { Text("Share") },
        leadingContent = { Icon(Icons.Default.Share, contentDescription = null) },
        modifier = Modifier.clickable {
          onDismiss()
          shareVideo(context, video)
        },
      )
      ListItem(
        headlineContent = { Text("Open in YouTube") },
        leadingContent = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null) },
        modifier = Modifier.clickable {
          onDismiss()
          openOnYouTube(context, video.vid)
        },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveToPlaylistSheet(
  video: VideoItem,
  library: LocalLibraryState,
  onDismiss: () -> Unit,
  onToggleWatchLater: () -> Unit,
  onToggleSaved: () -> Unit,
  onTogglePlaylist: (CustomPlaylist) -> Unit,
  onCreatePlaylist: (String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var showCreateDialog by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = LocalLiquidGlassPalette.current.glassElevated,
  ) {
    Column(modifier = Modifier.padding(bottom = 24.dp)) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Save video to…", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        TextButton(onClick = { showCreateDialog = true }) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("New playlist")
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      ListItem(
        headlineContent = { Text("Watch later") },
        leadingContent = {
          Checkbox(
            checked = video.vid in library.watchLaterSet,
            onCheckedChange = { onToggleWatchLater() },
          )
        },
        modifier = Modifier.clickable { onToggleWatchLater() },
      )

      ListItem(
        headlineContent = { Text("Saved videos") },
        leadingContent = {
          Checkbox(
            checked = video.vid in library.savedSet,
            onCheckedChange = { onToggleSaved() },
          )
        },
        modifier = Modifier.clickable { onToggleSaved() },
      )

      library.customPlaylists.forEach { playlist ->
        val checked = video.vid in playlist.videoIds
        ListItem(
          headlineContent = { Text(playlist.name) },
          supportingContent = { Text("${playlist.videoIds.size} videos") },
          leadingContent = {
            Checkbox(
              checked = checked,
              onCheckedChange = { onTogglePlaylist(playlist) },
            )
          },
          modifier = Modifier.clickable { onTogglePlaylist(playlist) },
        )
      }
    }
  }

  if (showCreateDialog) {
    CreatePlaylistDialog(
      onDismiss = { showCreateDialog = false },
      onCreate = { name ->
        onCreatePlaylist(name)
        showCreateDialog = false
      },
    )
  }
}

@Composable
fun CreatePlaylistDialog(
  onDismiss: () -> Unit,
  onCreate: (String) -> Unit,
  title: String = "New playlist",
  initialName: String = "",
) {
  var name by remember(initialName) { mutableStateOf(initialName) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Playlist name") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    },
    confirmButton = {
      TextButton(
        onClick = { if (name.isNotBlank()) onCreate(name.trim()) },
        enabled = name.isNotBlank(),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
