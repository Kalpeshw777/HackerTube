package org.hackertube.app.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Immutable
@Serializable
data class CategoryRef(
  val id: String = "",
  val name: String = "",
  val description: String? = null,
  val area: String? = null,
  @SerialName("area_name") val areaName: String? = null,
)

@Immutable
@Serializable
data class Quote(
  val text: String = "",
  val id: Long? = null,
  val year: String? = null,
)

@Immutable
@Serializable
data class HnStats(
  val mentions: Int = 0,
  val recommenders: Int = 0,
  val stances: Map<String, Int> = emptyMap(),
  @SerialName("rec_months") val recMonths: Int = 0,
  val strong: Int = 0,
  val first: String = "",
  val last: String = "",
  @SerialName("last_rec") val lastRec: String? = null,
)

@Immutable
@Serializable
data class VideoItem(
  val vid: String = "",
  val title: String = "",
  val channel: String = "",
  val published: String? = null,
  @SerialName("duration_s") val durationS: Int = 0,
  val views: Long? = null,
  val likes: Long? = null,
  val thumbnail: String? = null,
  val summary: String = "",
  @SerialName("why_hn") val whyHn: String = "",
  @SerialName("content_type") val contentType: String = "",
  val level: String = "",
  @SerialName("shelf_life") val shelfLife: String = "",
  @SerialName("primary_topic") val primaryTopic: String = "",
  val tags: List<String> = emptyList(),
  val categories: List<CategoryRef> = emptyList(),
  val quote: Quote? = null,
  val hn: HnStats = HnStats(),
  val score: Double = 0.0,
  val whys: List<String> = emptyList(),
  val reason: String? = null,
  val source: String? = null,
  val via: String? = null,
  val note: String? = null,
)

@Immutable
@Serializable
data class HnComment(
  val id: Long = 0L,
  val author: String = "",
  val ym: String = "",
  val story: String = "",
  val stance: String = "rec",
  val why: String? = null,
  val quote: String? = null,
  val text: String = "",
)

@Immutable
@Serializable
data class VideoDetailResponse(
  val video: VideoItem,
  val comments: List<HnComment> = emptyList(),
)

@Immutable
@Serializable
data class SearchResponse(
  val weak: Boolean = false,
  val results: List<VideoItem> = emptyList(),
)

@Immutable
@Serializable
data class BrowseCategory(
  val id: String = "",
  val name: String = "",
  val count: Int = 0,
)

@Immutable
@Serializable
data class BrowseArea(
  val id: String = "",
  val name: String = "",
  val count: Int = 0,
  val categories: List<BrowseCategory> = emptyList(),
)

@Immutable
@Serializable
data class PlaylistSummary(
  val slug: String = "",
  val title: String = "",
  val pitch: String = "",
  val kind: String? = null,
  val tier: String? = null,
  val minutes: Int = 0,
  val count: Int = 0,
  val cover: List<String> = emptyList(),
)

@Immutable
@Serializable
data class PlaylistDetail(
  val slug: String = "",
  val title: String = "",
  val tier: String? = null,
  val kind: String? = null,
  val pitch: String = "",
  val intro: String = "",
  val videos: List<VideoItem> = emptyList(),
  val minutes: Int = 0,
)

@Immutable
@Serializable
data class SiteStats(
  val videos: Int = 0,
  val comments: Int = 0,
  val recommenders: Int = 0,
  @SerialName("first_year") val firstYear: String = "",
  @SerialName("last_year") val lastYear: String = "",
  val areas: Int = 0,
  val categories: Int = 0,
)

@Immutable
@Serializable
data class VideoFilters(
  val date: String = "",
  val type: String = "",
  val dur: String = "",
  val gems: Boolean = false,
  val evergreen: Boolean = false,
  val sort: String = "",
) {
  val hasActiveFilters: Boolean
    get() = date.isNotEmpty() || type.isNotEmpty() || dur.isNotEmpty() || gems || evergreen || sort.isNotEmpty()

  val hasNarrowingFilters: Boolean
    get() = date.isNotEmpty() || type.isNotEmpty() || dur.isNotEmpty() || gems || evergreen
}

@Immutable
@Serializable
data class HistoryEntry(
  val video: VideoItem,
  val watchedAtMs: Long,
  val watchCount: Int = 1,
)

@Immutable
@Serializable
data class CustomPlaylist(
  val id: String,
  val name: String,
  val description: String = "",
  val createdAtMs: Long,
  val videoIds: List<String> = emptyList(),
)

@Serializable
enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

@Serializable
enum class PerformanceMode {
  AUTO,
  HIGH_QUALITY,
  LOW_END_SMOOTH,
}

@Immutable
@Serializable
data class AppSettings(
  val useVideoFrames: Boolean = true,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val autoplayEmbed: Boolean = true,
  val pauseWatchHistory: Boolean = false,
  val performanceMode: PerformanceMode = PerformanceMode.AUTO,
  val backgroundAudio: Boolean = true,
  val pipEnabled: Boolean = true,
  val anonymousAnalytics: Boolean = true,
  val hasCompletedOnboarding: Boolean = false,
  val preferredTopics: List<String> = emptyList(),
  val preferredSpeed: Float = 1.0f,
)

@Immutable
@Serializable
data class LocalLibraryState(
  val likedIds: List<String> = emptyList(),
  val dislikedIds: List<String> = emptyList(),
  val watchLaterIds: List<String> = emptyList(),
  val savedIds: List<String> = emptyList(),
  val history: List<HistoryEntry> = emptyList(),
  val customPlaylists: List<CustomPlaylist> = emptyList(),
  val subscribedChannels: List<String> = emptyList(),
  val recentSearches: List<String> = emptyList(),
  val videoCache: Map<String, VideoItem> = emptyMap(),
  val settings: AppSettings = AppSettings(),
) {
  @Transient val likedSet: Set<String> = likedIds.toHashSet()
  @Transient val dislikedSet: Set<String> = dislikedIds.toHashSet()
  @Transient val watchLaterSet: Set<String> = watchLaterIds.toHashSet()
  @Transient val savedSet: Set<String> = savedIds.toHashSet()
  @Transient val subscribedSet: Set<String> = subscribedChannels.toHashSet()
}

@Serializable
enum class CollectionType {
  HISTORY,
  WATCH_LATER,
  LIKED,
  SAVED,
}
