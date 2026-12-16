package org.hackertube.app

import org.hackertube.app.data.model.GitHubReleaseAssetDto
import org.hackertube.app.data.model.GitHubReleaseDto
import org.hackertube.app.update.AppVersion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionTest {
  @Test
  fun isNewerVersionComparesSemverCorrectly() {
    assertTrue(AppVersion.isNewerVersion("v1.2.0", "1.1.0"))
    assertTrue(AppVersion.isNewerVersion("1.10.0", "1.2.0"))
    assertTrue(AppVersion.isNewerVersion("2.0", "1.9.9"))
    assertTrue(AppVersion.isNewerVersion("1.2.0", "1.2.0-rc1"))

    assertFalse(AppVersion.isNewerVersion("v1.1.0", "1.1.0"))
    assertFalse(AppVersion.isNewerVersion("1.2", "1.2.0"))
    assertFalse(AppVersion.isNewerVersion("1.0.9", "1.1.0"))
    assertFalse(AppVersion.isNewerVersion("1.2.0-beta1", "1.2.0"))
    assertFalse(AppVersion.isNewerVersion("", "1.1.0"))
    assertFalse(AppVersion.isNewerVersion("invalid-tag", "1.1.0"))
  }

  @Test
  fun selectApkAssetPrefersReleaseApkOverDebugApk() {
    val debugApk = GitHubReleaseAssetDto(
      name = "app-debug.apk",
      browserDownloadUrl = "https://example.com/app-debug.apk",
      size = 10_000L,
    )
    val releaseApk = GitHubReleaseAssetDto(
      name = "app-release.apk",
      browserDownloadUrl = "https://example.com/app-release.apk",
      size = 5_000L,
    )
    val notesTxt = GitHubReleaseAssetDto(
      name = "checksums.txt",
      browserDownloadUrl = "https://example.com/checksums.txt",
      size = 100L,
    )

    val selected = AppVersion.selectApkAsset(listOf(notesTxt, debugApk, releaseApk))
    assertNotNull(selected)
    assertEquals("app-release.apk", selected?.name)
  }

  @Test
  fun toAppUpdateInfoIgnoresDraftAndPrerelease() {
    val draft = GitHubReleaseDto(tagName = "v1.2.0", draft = true)
    val prerelease = GitHubReleaseDto(tagName = "v1.2.0-rc1", prerelease = true)
    assertNull(AppVersion.toAppUpdateInfo(draft, "https://github.com/Kalpeshw777/HackerTube/releases/latest"))
    assertNull(AppVersion.toAppUpdateInfo(prerelease, "https://github.com/Kalpeshw777/HackerTube/releases/latest"))

    val stable = GitHubReleaseDto(
      tagName = "v1.2.0",
      name = "HackerTube 1.2.0",
      body = "Added auto-updater",
      htmlUrl = "https://github.com/Kalpeshw777/HackerTube/releases/tag/v1.2.0",
      assets = listOf(
        GitHubReleaseAssetDto(
          name = "app-release.apk",
          browserDownloadUrl = "https://example.com/app-release.apk",
          size = 4_200_000L,
        ),
      ),
    )
    val info = AppVersion.toAppUpdateInfo(stable, "https://github.com/Kalpeshw777/HackerTube/releases/latest")
    assertNotNull(info)
    assertEquals("1.2.0", info?.version)
    assertEquals("https://example.com/app-release.apk", info?.apkDownloadUrl)
    assertEquals(4_200_000L, info?.apkSizeBytes)
  }

  @Test
  fun fromReleaseRedirectUrlParsesTagAndDownloadUrl() {
    val parsed = AppVersion.fromReleaseRedirectUrl(
      "https://github.com/Kalpeshw777/HackerTube/releases/tag/v1.3.1",
    )
    assertNotNull(parsed)
    assertEquals("1.3.1", parsed?.version)
    assertEquals("v1.3.1", parsed?.tagName)
    assertEquals(
      "https://github.com/Kalpeshw777/HackerTube/releases/download/v1.3.1/app-release.apk",
      parsed?.apkDownloadUrl,
    )
    assertNull(AppVersion.fromReleaseRedirectUrl("https://github.com/Kalpeshw777/HackerTube/releases"))
  }
}
