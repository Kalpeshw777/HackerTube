package org.hackertube.app

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.hackertube.app.data.model.CollectionType
import org.hackertube.app.data.model.VideoFilters

@Serializable
data object Main : NavKey

@Serializable
data class SearchRoute(val initialQuery: String = "") : NavKey

@Serializable
data class BrowseRoute(
  val title: String,
  val areaId: String = "",
  val catId: String = "",
  val initialFilters: VideoFilters = VideoFilters(),
) : NavKey

@Serializable
data class PlaylistDetailRoute(val slug: String, val title: String = "") : NavKey

@Serializable
data class LocalCollectionRoute(val type: CollectionType) : NavKey

@Serializable
data class CustomPlaylistDetailRoute(val playlistId: String) : NavKey

@Serializable
data class ChannelVideosRoute(val channelName: String) : NavKey

@Serializable
data class WatchRoute(
  val vid: String,
  val queueVids: List<String> = emptyList(),
  val queueTitle: String = "",
) : NavKey

@Serializable
data object SettingsRoute : NavKey
