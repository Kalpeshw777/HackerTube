package org.hackertube.app.data.local

import android.content.Context
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import com.posthog.PostHog
import org.hackertube.app.data.model.AppSettings
import org.hackertube.app.data.model.CustomPlaylist
import org.hackertube.app.data.model.HistoryEntry
import org.hackertube.app.data.model.LocalLibraryState
import org.hackertube.app.data.model.VideoItem

/**
 * Persists all user state locally on device with zero sign-in.
 * Feed video caching is kept in an isolated ConcurrentHashMap + debounced disk cache
 * so background caching never triggers UI recompositions during scrolling.
 */
class LocalLibraryStore(private val storageFile: File) {
  constructor(context: Context) : this(File(context.filesDir, "hackertube_library.json"))

  private val cacheFile = File(storageFile.parentFile, "${storageFile.nameWithoutExtension}_cache.json")
  private val mutex = Mutex()
  private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var cachePersistJob: Job? = null

  private val json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    encodeDefaults = true
  }

  private val memoryCache = ConcurrentHashMap<String, VideoItem>()

  private val _state = MutableStateFlow(loadInitial())
  val state: StateFlow<LocalLibraryState> = _state.asStateFlow()

  private fun loadInitial(): LocalLibraryState {
    val base = if (storageFile.exists()) {
      runCatching { json.decodeFromString<LocalLibraryState>(storageFile.readText()) }
        .getOrElse { LocalLibraryState() }
    } else {
      LocalLibraryState()
    }
    base.videoCache.forEach { (k, v) -> memoryCache[k] = v }
    if (cacheFile.exists()) {
      runCatching {
        val extra = json.decodeFromString<Map<String, VideoItem>>(cacheFile.readText())
        extra.forEach { (k, v) -> memoryCache.putIfAbsent(k, v) }
      }
    }
    return base
  }

  fun getCachedVideo(vid: String): VideoItem? = memoryCache[vid] ?: _state.value.videoCache[vid]

  private fun scheduleCacheFlush() {
    cachePersistJob?.cancel()
    cachePersistJob = ioScope.launch {
      delay(1500)
      runCatching {
        val snapshot = memoryCache.entries.take(500).associate { it.key to it.value }
        val tmp = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
        tmp.writeText(json.encodeToString(snapshot))
        if (!tmp.renameTo(cacheFile)) {
          cacheFile.writeText(tmp.readText())
          tmp.delete()
        }
      }
    }
  }

  private suspend fun update(transform: (LocalLibraryState) -> LocalLibraryState) {
    mutex.withLock {
      val next = transform(_state.value)
      _state.value = next
      withContext(Dispatchers.IO) {
        val tmp = File(storageFile.parentFile, "${storageFile.name}.tmp")
        tmp.writeText(json.encodeToString(LocalLibraryState.serializer(), next))
        if (!tmp.renameTo(storageFile)) {
          storageFile.writeText(tmp.readText())
          tmp.delete()
        }
      }
    }
  }

  /**
   * Caches feed/search/related videos in memory and schedules a debounced background flush
   * WITHOUT emitting a new StateFlow snapshot to UI observers.
   */
  fun cacheVideos(videos: List<VideoItem>) {
    if (videos.isEmpty()) return
    var changed = false
    for (v in videos) {
      if (v.vid.isNotEmpty()) {
        memoryCache[v.vid] = v
        changed = true
      }
    }
    if (memoryCache.size > 650) {
      val cur = _state.value
      val pinned = buildSet {
        addAll(cur.likedIds)
        addAll(cur.watchLaterIds)
        addAll(cur.savedIds)
        cur.customPlaylists.forEach { addAll(it.videoIds) }
        cur.history.forEach { add(it.video.vid) }
      }
      val iterator = memoryCache.keys.iterator()
      while (memoryCache.size > 500 && iterator.hasNext()) {
        val k = iterator.next()
        if (k !in pinned) iterator.remove()
      }
    }
    if (changed) scheduleCacheFlush()
  }

  private fun pinnedCache(cur: LocalLibraryState, extra: VideoItem? = null): Map<String, VideoItem> {
    if (extra != null && extra.vid.isNotEmpty()) memoryCache[extra.vid] = extra
    val map = LinkedHashMap<String, VideoItem>(cur.videoCache)
    if (extra != null && extra.vid.isNotEmpty()) map[extra.vid] = extra
    val pinnedIds = buildSet {
      addAll(cur.likedIds)
      addAll(cur.watchLaterIds)
      addAll(cur.savedIds)
      cur.customPlaylists.forEach { addAll(it.videoIds) }
    }
    pinnedIds.forEach { id ->
      memoryCache[id]?.let { map[id] = it }
    }
    // Trim non-pinned entries if needed
    if (map.size > 400) {
      val trimmed = LinkedHashMap<String, VideoItem>()
      pinnedIds.forEach { id -> map[id]?.let { trimmed[id] = it } }
      return trimmed
    }
    return map
  }

  suspend fun toggleLike(video: VideoItem): Boolean {
    var nowLiked = false
    update { cur ->
      val likes = cur.likedIds.toMutableList()
      val dislikes = cur.dislikedIds.toMutableList()
      if (likes.remove(video.vid)) {
        nowLiked = false
      } else {
        likes.add(video.vid)
        dislikes.remove(video.vid)
        nowLiked = true
      }
      val nextBase = cur.copy(likedIds = likes, dislikedIds = dislikes)
      nextBase.copy(videoCache = pinnedCache(nextBase, video))
    }
    if (nowLiked) {
      PostHog.capture(
        event = "video_liked",
        properties = mapOf("video_id" to video.vid, "channel" to video.channel),
      )
    }
    return nowLiked
  }

  suspend fun toggleDislike(video: VideoItem): Boolean {
    var nowDisliked = false
    update { cur ->
      val likes = cur.likedIds.toMutableList()
      val dislikes = cur.dislikedIds.toMutableList()
      if (dislikes.remove(video.vid)) {
        nowDisliked = false
      } else {
        dislikes.add(video.vid)
        likes.remove(video.vid)
        nowDisliked = true
      }
      val nextBase = cur.copy(likedIds = likes, dislikedIds = dislikes)
      nextBase.copy(videoCache = pinnedCache(nextBase, video))
    }
    return nowDisliked
  }

  suspend fun toggleWatchLater(video: VideoItem): Boolean {
    var added = false
    update { cur ->
      val list = cur.watchLaterIds.toMutableList()
      if (list.remove(video.vid)) {
        added = false
      } else {
        list.add(video.vid)
        added = true
      }
      val nextBase = cur.copy(watchLaterIds = list)
      nextBase.copy(videoCache = pinnedCache(nextBase, video))
    }
    PostHog.capture(
      event = "video_watch_later_toggled",
      properties = mapOf("video_id" to video.vid, "channel" to video.channel, "added" to added),
    )
    return added
  }

  suspend fun toggleSaved(video: VideoItem): Boolean {
    var added = false
    update { cur ->
      val list = cur.savedIds.toMutableList()
      if (list.remove(video.vid)) {
        added = false
      } else {
        list.add(video.vid)
        added = true
      }
      val nextBase = cur.copy(savedIds = list)
      nextBase.copy(videoCache = pinnedCache(nextBase, video))
    }
    PostHog.capture(
      event = "video_saved_toggled",
      properties = mapOf("video_id" to video.vid, "channel" to video.channel, "added" to added),
    )
    return added
  }

  suspend fun recordHistory(video: VideoItem) {
    if (video.vid.isEmpty()) return
    memoryCache[video.vid] = video
    update { cur ->
      if (cur.settings.pauseWatchHistory) {
        return@update cur
      }
      val existing = cur.history.find { it.video.vid == video.vid }
      val newEntry = HistoryEntry(
        video = video,
        watchedAtMs = System.currentTimeMillis(),
        watchCount = (existing?.watchCount ?: 0) + 1,
      )
      val nextHistory = listOf(newEntry) + cur.history.filterNot { it.video.vid == video.vid }
      cur.copy(history = nextHistory.take(500))
    }
  }

  suspend fun removeFromHistory(vid: String) {
    update { cur -> cur.copy(history = cur.history.filterNot { it.video.vid == vid }) }
  }

  suspend fun clearHistory() {
    update { cur -> cur.copy(history = emptyList()) }
  }

  suspend fun createPlaylist(name: String, description: String = "", initialVideo: VideoItem? = null): CustomPlaylist {
    val cleanName = name.trim().ifEmpty { "Untitled Playlist" }
    val created = CustomPlaylist(
      id = UUID.randomUUID().toString(),
      name = cleanName,
      description = description.trim(),
      createdAtMs = System.currentTimeMillis(),
      videoIds = if (initialVideo != null) listOf(initialVideo.vid) else emptyList(),
    )
    update { cur ->
      val nextBase = cur.copy(customPlaylists = listOf(created) + cur.customPlaylists)
      nextBase.copy(videoCache = pinnedCache(nextBase, initialVideo))
    }
    PostHog.capture(
      event = "playlist_created",
      properties = mapOf("has_initial_video" to (initialVideo != null)),
    )
    return created
  }

  suspend fun deletePlaylist(playlistId: String) {
    update { cur ->
      cur.copy(customPlaylists = cur.customPlaylists.filterNot { it.id == playlistId })
    }
  }

  suspend fun renamePlaylist(playlistId: String, newName: String) {
    val clean = newName.trim()
    if (clean.isEmpty()) return
    update { cur ->
      cur.copy(
        customPlaylists = cur.customPlaylists.map { pl ->
          if (pl.id == playlistId) pl.copy(name = clean) else pl
        }
      )
    }
  }

  suspend fun toggleVideoInPlaylist(playlistId: String, video: VideoItem): Boolean {
    var added = false
    update { cur ->
      val nextPlaylists = cur.customPlaylists.map { pl ->
        if (pl.id != playlistId) {
          pl
        } else {
          val vids = pl.videoIds.toMutableList()
          if (vids.remove(video.vid)) {
            added = false
          } else {
            vids.add(video.vid)
            added = true
          }
          pl.copy(videoIds = vids)
        }
      }
      val nextBase = cur.copy(customPlaylists = nextPlaylists)
      nextBase.copy(videoCache = pinnedCache(nextBase, video))
    }
    if (added) {
      PostHog.capture(
        event = "video_added_to_playlist",
        properties = mapOf("video_id" to video.vid, "channel" to video.channel),
      )
    }
    return added
  }

  suspend fun toggleSubscribeChannel(channel: String): Boolean {
    if (channel.isBlank()) return false
    var subscribed = false
    update { cur ->
      val list = cur.subscribedChannels.toMutableList()
      if (list.remove(channel)) {
        subscribed = false
      } else {
        list.add(0, channel)
        subscribed = true
      }
      cur.copy(subscribedChannels = list)
    }
    PostHog.capture(
      event = "channel_subscription_toggled",
      properties = mapOf("channel" to channel, "subscribed" to subscribed),
    )
    return subscribed
  }

  suspend fun addSearchQuery(query: String) {
    val q = query.trim()
    if (q.isEmpty()) return
    update { cur ->
      val next = listOf(q) + cur.recentSearches.filterNot { it.equals(q, ignoreCase = true) }
      cur.copy(recentSearches = next.take(25))
    }
  }

  suspend fun removeSearchQuery(query: String) {
    update { cur -> cur.copy(recentSearches = cur.recentSearches.filterNot { it == query }) }
  }

  suspend fun clearSearchHistory() {
    update { cur -> cur.copy(recentSearches = emptyList()) }
  }

  suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
    update { cur -> cur.copy(settings = transform(cur.settings)) }
  }

  fun exportJson(): String = json.encodeToString(LocalLibraryState.serializer(), _state.value)

  suspend fun importJson(raw: String): Result<Unit> = runCatching {
    val decoded = json.decodeFromString(LocalLibraryState.serializer(), raw)
    decoded.videoCache.forEach { (k, v) -> memoryCache[k] = v }
    update { decoded }
  }
}
