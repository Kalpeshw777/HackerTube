package org.hackertube.app.data.network

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.hackertube.app.data.model.BrowseArea
import org.hackertube.app.data.model.PlaylistDetail
import org.hackertube.app.data.model.PlaylistSummary
import org.hackertube.app.data.model.SearchResponse
import org.hackertube.app.data.model.SiteStats
import org.hackertube.app.data.model.VideoDetailResponse
import org.hackertube.app.data.model.VideoFilters
import org.hackertube.app.data.model.VideoItem

class ApiHttpException(val statusCode: Int, message: String) : IOException(message)

class HackerTubeApi(
  private val client: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(25, TimeUnit.SECONDS)
      .build(),
  private val json: Json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    isLenient = true
  },
) {
  companion object {
    private const val BASE_URL = "https://hackertube.org"
  }

  private suspend inline fun <reified T> get(path: String, queryParams: Map<String, String> = emptyMap()): T =
    withContext(Dispatchers.IO) {
      val urlBuilder = (BASE_URL + path).toHttpUrl().newBuilder()
      queryParams.forEach { (k, v) ->
        if (v.isNotEmpty()) urlBuilder.addQueryParameter(k, v)
      }
      val request =
        Request.Builder()
          .url(urlBuilder.build())
          .header("Accept", "application/json")
          .header("User-Agent", "HackerTubeAndroid/1.0")
          .build()
      client.newCall(request).execute().use { response ->
        val body = response.body?.string() ?: ""
        if (!response.isSuccessful) {
          throw ApiHttpException(response.code, "HTTP ${response.code}: ${response.message}")
        }
        json.decodeFromString<T>(body)
      }
    }

  suspend fun getFeed(
    likes: List<String>,
    dislikes: List<String>,
    seen: List<String>,
    seed: String,
    offset: Int = 0,
    n: Int = 36,
  ): List<VideoItem> {
    val params = buildMap {
      put("like", likes.takeLast(120).joinToString(","))
      put("dislike", dislikes.takeLast(120).joinToString(","))
      put("seen", seen.take(150).joinToString(","))
      put("seed", seed)
      put("offset", offset.toString())
      put("n", n.toString())
    }
    return get("/api/feed", params)
  }

  suspend fun getList(
    cat: String = "",
    area: String = "",
    filters: VideoFilters = VideoFilters(),
    offset: Int = 0,
    n: Int = 36,
  ): List<VideoItem> {
    val params = buildMap {
      if (cat.isNotEmpty()) put("cat", cat)
      if (area.isNotEmpty()) put("area", area)
      if (filters.date.isNotEmpty()) put("date", filters.date)
      if (filters.type.isNotEmpty()) put("type", filters.type)
      if (filters.dur.isNotEmpty()) put("dur", filters.dur)
      if (filters.gems) put("gems", "1")
      if (filters.evergreen) put("evergreen", "1")
      if (filters.sort.isNotEmpty()) put("sort", filters.sort)
      put("offset", offset.toString())
      put("n", n.toString())
    }
    return get("/api/list", params)
  }

  suspend fun search(query: String, filters: VideoFilters = VideoFilters()): SearchResponse {
    val params = buildMap {
      put("q", query)
      if (filters.date.isNotEmpty()) put("date", filters.date)
      if (filters.type.isNotEmpty()) put("type", filters.type)
      if (filters.dur.isNotEmpty()) put("dur", filters.dur)
      if (filters.gems) put("gems", "1")
      if (filters.evergreen) put("evergreen", "1")
      if (filters.sort.isNotEmpty()) put("sort", filters.sort)
    }
    return get("/api/search", params)
  }

  suspend fun getVideo(vid: String): VideoDetailResponse = get("/api/video", mapOf("vid" to vid))

  suspend fun getRelated(vid: String, n: Int = 20): List<VideoItem> =
    get("/api/related", mapOf("vid" to vid, "n" to n.toString()))

  suspend fun getDocs(vids: List<String>): List<VideoItem> {
    if (vids.isEmpty()) return emptyList()
    val result = mutableListOf<VideoItem>()
    for (chunk in vids.chunked(80)) {
      result += get<List<VideoItem>>("/api/docs", mapOf("vids" to chunk.joinToString(",")))
    }
    return result
  }

  suspend fun getBrowse(): List<BrowseArea> = get("/api/browse")

  suspend fun getPlaylists(): List<PlaylistSummary> = get("/api/playlists")

  suspend fun getPlaylist(slug: String): PlaylistDetail = get("/api/playlist", mapOf("slug" to slug))

  suspend fun getStats(): SiteStats = get("/api/stats")
}
