package org.hackertube.app.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GitHubReleaseAssetDto(
  val name: String = "",
  @SerialName("browser_download_url") val browserDownloadUrl: String = "",
  val size: Long = 0L,
  @SerialName("content_type") val contentType: String = "",
)

@Serializable
data class GitHubReleaseDto(
  @SerialName("tag_name") val tagName: String = "",
  val name: String = "",
  val body: String = "",
  @SerialName("html_url") val htmlUrl: String = "",
  val draft: Boolean = false,
  val prerelease: Boolean = false,
  val assets: List<GitHubReleaseAssetDto> = emptyList(),
)

@Immutable
@Serializable
data class AppUpdateInfo(
  val version: String,
  val tagName: String,
  val title: String,
  val releaseNotes: String,
  val apkDownloadUrl: String? = null,
  val apkSizeBytes: Long = 0L,
  val releasePageUrl: String,
)
