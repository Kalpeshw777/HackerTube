package org.hackertube.app

import kotlinx.coroutines.test.runTest
import org.hackertube.app.data.local.LocalLibraryStore
import org.hackertube.app.data.model.VideoItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LocalLibraryStoreTest {
  @get:Rule
  val tmpDir = TemporaryFolder()

  private fun sampleVideo(id: String, channel: String = "TestChannel") = VideoItem(
    vid = id,
    title = "Talk $id",
    channel = channel,
    durationS = 1200,
  )

  @Test
  fun likesAndDislikesAreMutuallyExclusiveAndPersisted() = runTest {
    val file = tmpDir.newFile("lib1.json")
    val store = LocalLibraryStore(file)
    val v = sampleVideo("v1")

    assertTrue(store.toggleLike(v))
    assertEquals(listOf("v1"), store.state.value.likedIds)
    assertTrue(store.state.value.dislikedIds.isEmpty())

    assertTrue(store.toggleDislike(v))
    assertTrue(store.state.value.likedIds.isEmpty())
    assertEquals(listOf("v1"), store.state.value.dislikedIds)

    val reloaded = LocalLibraryStore(file)
    assertEquals(listOf("v1"), reloaded.state.value.dislikedIds)
    assertEquals("Talk v1", reloaded.state.value.videoCache["v1"]?.title)
  }

  @Test
  fun watchHistoryDeduplicatesMovesToTopAndRespectsPause() = runTest {
    val file = tmpDir.newFile("lib2.json")
    val store = LocalLibraryStore(file)
    val v1 = sampleVideo("v1")
    val v2 = sampleVideo("v2")

    store.recordHistory(v1)
    store.recordHistory(v2)
    store.recordHistory(v1)

    val history = store.state.value.history
    assertEquals(listOf("v1", "v2"), history.map { it.video.vid })
    assertEquals(2, history.first().watchCount)

    store.updateSettings { it.copy(pauseWatchHistory = true) }
    store.recordHistory(sampleVideo("v3"))
    assertEquals(listOf("v1", "v2"), store.state.value.history.map { it.video.vid })

    store.removeFromHistory("v1")
    assertEquals(listOf("v2"), store.state.value.history.map { it.video.vid })

    store.clearHistory()
    assertTrue(store.state.value.history.isEmpty())
  }

  @Test
  fun watchLaterSavedAndCustomPlaylistsWorkWithoutAccount() = runTest {
    val file = tmpDir.newFile("lib3.json")
    val store = LocalLibraryStore(file)
    val v1 = sampleVideo("v1")
    val v2 = sampleVideo("v2")

    assertTrue(store.toggleWatchLater(v1))
    assertTrue(store.toggleSaved(v2))
    val pl = store.createPlaylist("Systems Talks", initialVideo = v1)
    assertTrue(store.toggleVideoInPlaylist(pl.id, v2))

    assertEquals(listOf("v1", "v2"), store.state.value.customPlaylists.first().videoIds)
    assertFalse(store.toggleVideoInPlaylist(pl.id, v1))
    assertEquals(listOf("v2"), store.state.value.customPlaylists.first().videoIds)

    val exported = store.exportJson()
    val store2 = LocalLibraryStore(tmpDir.newFile("lib3_copy.json"))
    assertTrue(store2.importJson(exported).isSuccess)
    assertEquals(listOf("v1"), store2.state.value.watchLaterIds)
    assertEquals(listOf("v2"), store2.state.value.savedIds)
    assertEquals("Systems Talks", store2.state.value.customPlaylists.first().name)
  }
}
