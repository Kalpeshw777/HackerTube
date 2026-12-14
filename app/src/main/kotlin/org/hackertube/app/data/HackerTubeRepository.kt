package org.hackertube.app.data

import kotlin.random.Random
import kotlinx.coroutines.flow.StateFlow
import org.hackertube.app.data.local.LocalLibraryStore
import org.hackertube.app.data.model.BrowseArea
import org.hackertube.app.data.model.LocalLibraryState
import org.hackertube.app.data.model.PlaylistDetail
import org.hackertube.app.data.model.PlaylistSummary
import org.hackertube.app.data.model.SearchResponse
import org.hackertube.app.data.model.SiteStats
import org.hackertube.app.data.model.VideoDetailResponse
import org.hackertube.app.data.model.VideoFilters
import org.hackertube.app.data.model.VideoItem
import org.hackertube.app.data.network.HackerTubeApi

class HackerTubeRepository(
  val api: HackerTubeApi,
  val local: LocalLibraryStore,
) {
  val libraryState: StateFlow<LocalLibraryState> = local.state

  private var feedSeed: String = Random.nextInt(100_000_000, 999_999_999).toString()
  private var browseCache: List<BrowseArea>? = null
  private var playlistsCache: List<PlaylistSummary>? = null
  private val homeTabCache = mutableMapOf<String, List<VideoItem>>()

  fun getCachedHomeTab(modeKey: String): List<VideoItem> = homeTabCache[modeKey].orEmpty()

  fun setCachedHomeTab(modeKey: String, items: List<VideoItem>) {
    homeTabCache[modeKey] = items
  }

  fun rerollSeed() {
    feedSeed = Random.nextInt(100_000_000, 999_999_999).toString()
    homeTabCache.clear()
  }

  suspend fun getHomeFeed(offset: Int, n: Int = 36): List<VideoItem> {
    val cur = local.state.value
    val seenIds = cur.history.map { it.video.vid }
    return api.getFeed(
      likes = cur.likedIds,
      dislikes = cur.dislikedIds,
      seen = seenIds,
      seed = feedSeed,
      offset = offset,
      n = n,
    )
  }

  suspend fun getList(
    cat: String = "",
    area: String = "",
    filters: VideoFilters = VideoFilters(),
    offset: Int = 0,
    n: Int = 36,
  ): List<VideoItem> = api.getList(cat = cat, area = area, filters = filters, offset = offset, n = n)

  suspend fun search(query: String, filters: VideoFilters = VideoFilters()): SearchResponse =
    api.search(query, filters)

  suspend fun getVideo(vid: String): VideoDetailResponse {
    val detail = api.getVideo(vid)
    local.cacheVideos(listOf(detail.video))
    return detail
  }

  suspend fun getRelated(vid: String, n: Int = 20): List<VideoItem> = api.getRelated(vid, n)

  suspend fun getBrowse(forceRefresh: Boolean = false): List<BrowseArea> {
    if (!forceRefresh) browseCache?.let { return it }
    return api.getBrowse().also { browseCache = it }
  }

  suspend fun getPlaylists(forceRefresh: Boolean = false): List<PlaylistSummary> {
    if (!forceRefresh) playlistsCache?.let { return it }
    return api.getPlaylists().also { playlistsCache = it }
  }

  suspend fun getPlaylist(slug: String): PlaylistDetail = api.getPlaylist(slug)

  suspend fun getStats(): SiteStats = api.getStats()

  /**
   * Resolves a list of video IDs (newest-first or as supplied) using local cache first,
   * and fetches missing or fresher docs from /api/docs when online.
   */
  suspend fun resolveVideos(vidsNewestFirst: List<String>): List<VideoItem> {
    if (vidsNewestFirst.isEmpty()) return emptyList()
    val missing = vidsNewestFirst.filter { local.getCachedVideo(it) == null }
    val fetched = if (missing.isNotEmpty()) {
      runCatching { api.getDocs(missing) }.getOrDefault(emptyList())
    } else {
      emptyList()
    }
    if (fetched.isNotEmpty()) local.cacheVideos(fetched)
    return vidsNewestFirst.mapNotNull { local.getCachedVideo(it) }
  }
}
