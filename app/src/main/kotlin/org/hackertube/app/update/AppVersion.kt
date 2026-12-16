package org.hackertube.app.update

import org.hackertube.app.data.model.AppUpdateInfo
import org.hackertube.app.data.model.GitHubReleaseAssetDto
import org.hackertube.app.data.model.GitHubReleaseDto

/**
 * Semantic version parser and comparator for GitHub release tags and installed APK version names.
 */
object AppVersion {
  private data class ParsedVersion(
    val numbers: List<Int>,
    val preRelease: String?,
  )

  fun normalize(raw: String): String =
    raw.trim().removePrefix("v").removePrefix("V").trim()

  private fun parse(raw: String): ParsedVersion? {
    val cleaned = normalize(raw).substringBefore('+')
    if (cleaned.isEmpty()) return null
    val core = cleaned.substringBefore('-')
    val preRelease = cleaned.substringAfter('-', missingDelimiterValue = "").ifEmpty { null }
    val parts = core.split('.')
    if (parts.isEmpty()) return null
    val numbers = parts.map { segment ->
      segment.toIntOrNull() ?: return null
    }
    return ParsedVersion(numbers = numbers, preRelease = preRelease)
  }

  /**
   * Returns true if [candidate] represents a strictly newer version than [current].
   */
  fun isNewerVersion(candidate: String, current: String): Boolean {
    val next = parse(candidate) ?: return false
    val installed = parse(current) ?: return false
    val maxLen = maxOf(next.numbers.size, installed.numbers.size)
    for (i in 0 until maxLen) {
      val a = next.numbers.getOrElse(i) { 0 }
      val b = installed.numbers.getOrElse(i) { 0 }
      if (a != b) return a > b
    }
    return when {
      next.preRelease == null && installed.preRelease != null -> true
      next.preRelease != null && installed.preRelease == null -> false
      next.preRelease != null && installed.preRelease != null ->
        next.preRelease.compareTo(installed.preRelease, ignoreCase = true) > 0
      else -> false
    }
  }

  fun selectApkAsset(assets: List<GitHubReleaseAssetDto>): GitHubReleaseAssetDto? {
    val apkAssets = assets.filter {
      it.name.endsWith(".apk", ignoreCase = true) && it.browserDownloadUrl.isNotBlank()
    }
    if (apkAssets.isEmpty()) return null
    return apkAssets.firstOrNull {
      it.name.contains("release", ignoreCase = true) && !it.name.contains("debug", ignoreCase = true)
    } ?: apkAssets.firstOrNull {
      !it.name.contains("debug", ignoreCase = true)
    } ?: apkAssets.first()
  }

  fun toAppUpdateInfo(release: GitHubReleaseDto, fallbackReleasePageUrl: String): AppUpdateInfo? {
    if (release.draft || release.prerelease) return null
    val normalizedVersion = normalize(release.tagName)
    if (parse(normalizedVersion) == null) return null
    val apkAsset = selectApkAsset(release.assets)
    return AppUpdateInfo(
      version = normalizedVersion,
      tagName = release.tagName.ifBlank { "v$normalizedVersion" },
      title = release.name.trim().ifEmpty { "HackerTube v$normalizedVersion" },
      releaseNotes = release.body.trim(),
      apkDownloadUrl = apkAsset?.browserDownloadUrl,
      apkSizeBytes = apkAsset?.size ?: 0L,
      releasePageUrl = release.htmlUrl.ifBlank { fallbackReleasePageUrl },
    )
  }
}
