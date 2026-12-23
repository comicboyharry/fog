package live.mehiz.mpvkt.ui.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NaturalOrderAndSortTest {

  @Test
  fun naturalOrderComparesEmbeddedNumbersNumerically() {
    assertTrue(NaturalOrderComparator.compare("ep2", "ep10") < 0)
    assertTrue(NaturalOrderComparator.compare("ep10", "ep2") > 0)

    val sorted = listOf("file10.mkv", "file2.mkv", "file1.mkv", "file20.mkv")
      .sortedWith(NaturalOrderComparator)
    assertEquals(listOf("file1.mkv", "file2.mkv", "file10.mkv", "file20.mkv"), sorted)
  }

  @Test
  fun naturalOrderTreatsLeadingZerosAndCaseEquivalently() {
    // Numeric segments match (1 == 1); deterministic tie-break orders '0' before '1'.
    assertTrue(NaturalOrderComparator.compare("ep01", "ep1") < 0)
    assertTrue(NaturalOrderComparator.compare("ep01", "ep2") < 0)
    assertEquals(0, NaturalOrderComparator.compare("apple", "Apple"))
    assertTrue(NaturalOrderComparator.compare("a2", "B1") < 0)
    assertTrue(NaturalOrderComparator.compare("vid", "video") < 0)
  }

  @Test
  fun naturalOrderHandlesMixedAlphanumericAndHugeNumbers() {
    val sorted = listOf("Season 10 Ep 1", "Season 2 Ep 10", "Season 2 Ep 3")
      .sortedWith(NaturalOrderComparator)
    assertEquals(listOf("Season 2 Ep 3", "Season 2 Ep 10", "Season 10 Ep 1"), sorted)

    // Exceeds Long.MAX_VALUE to verify digit-by-digit comparison without overflow
    val hugeA = "clip_9999999999999999999999999998"
    val hugeB = "clip_9999999999999999999999999999"
    assertTrue(NaturalOrderComparator.compare(hugeA, hugeB) < 0)
  }

  @Test
  fun shouldSkipFolderFiltersAndroidSystemAndHiddenMediaFolders() {
    assertTrue(MediaLibraryRepository.shouldSkipFolder("Android/data"))
    assertTrue(MediaLibraryRepository.shouldSkipFolder("android/data/com.example.app"))
    assertTrue(MediaLibraryRepository.shouldSkipFolder("/storage/emulated/0/Android/data/foo"))
    assertTrue(MediaLibraryRepository.shouldSkipFolder("Android/obb"))
    assertTrue(MediaLibraryRepository.shouldSkipFolder("Android/obb/com.game"))
    assertTrue(MediaLibraryRepository.shouldSkipFolder("Android\\data\\pkg"))
    assertTrue(MediaLibraryRepository.shouldSkipFolder("Movies/.thumbnails"))
    assertTrue(MediaLibraryRepository.shouldSkipFolder("DCIM/.TRASH/old"))
    assertTrue(MediaLibraryRepository.shouldSkipFolder(".nomedia"))
  }

  @Test
  fun shouldSkipFolderAllowsRegularAndSimilarNamedFolders() {
    assertFalse(MediaLibraryRepository.shouldSkipFolder(""))
    assertFalse(MediaLibraryRepository.shouldSkipFolder("   "))
    assertFalse(MediaLibraryRepository.shouldSkipFolder("/"))
    assertFalse(MediaLibraryRepository.shouldSkipFolder("Movies"))
    assertFalse(MediaLibraryRepository.shouldSkipFolder("Movies/2026/Sci-Fi"))
    assertFalse(MediaLibraryRepository.shouldSkipFolder("Downloads/Android/DataBackup"))
    assertFalse(MediaLibraryRepository.shouldSkipFolder("Movies/.trashcan"))
  }
}
