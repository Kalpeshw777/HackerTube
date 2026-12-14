package org.hackertube.app

import org.hackertube.app.data.model.VideoFilters
import org.hackertube.app.ui.common.formatDuration
import org.hackertube.app.ui.common.formatPlaylistDuration
import org.hackertube.app.ui.common.formatViews
import org.hackertube.app.ui.common.thumbnailUrls
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattersTest {
  @Test
  fun formatDuration_handlesSecondsMinutesHours() {
    assertEquals("", formatDuration(0))
    assertEquals("0:45", formatDuration(45))
    assertEquals("4:05", formatDuration(245))
    assertEquals("1:02:49", formatDuration(3769))
  }

  @Test
  fun formatViews_handlesThousandsMillionsBillions() {
    assertEquals("", formatViews(null))
    assertEquals("500 views", formatViews(500L))
    assertEquals("99K views", formatViews(99284L))
    assertEquals("1.5M views", formatViews(1_500_000L))
    assertEquals("2B views", formatViews(2_000_000_000L))
  }

  @Test
  fun formatPlaylistDuration_handlesHoursAndMinutes() {
    assertEquals("45 min", formatPlaylistDuration(45))
    assertEquals("2 hr", formatPlaylistDuration(120))
    assertEquals("6 hr 32 min", formatPlaylistDuration(392))
  }

  @Test
  fun thumbnailUrls_respectsFrameSetting() {
    val (framePrimary, frameFallback) = thumbnailUrls("abc123", useFrames = true)
    assertEquals("https://i.ytimg.com/vi/abc123/hq2.jpg", framePrimary)
    assertEquals("https://i.ytimg.com/vi/abc123/hqdefault.jpg", frameFallback)

    val (regPrimary, regFallback) = thumbnailUrls("abc123", useFrames = false)
    assertEquals("https://i.ytimg.com/vi/abc123/hqdefault.jpg", regPrimary)
    assertEquals("https://i.ytimg.com/vi/abc123/hqdefault.jpg", regFallback)
  }

  @Test
  fun videoFilters_detectsActiveFilters() {
    assertFalse(VideoFilters().hasActiveFilters)
    assertFalse(VideoFilters(sort = "recent").hasNarrowingFilters)
    assertTrue(VideoFilters(sort = "recent").hasActiveFilters)
    assertTrue(VideoFilters(gems = true).hasNarrowingFilters)
  }
}
