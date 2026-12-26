package com.nht.gif

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Verifies the frame file names [GifSplitRepository] looks for, which must match what FFmpeg
 * writes whatever the device language is.
 */
class GifSplitRepositoryTest {

  @Test
  fun `frame file names use ASCII digits under a Persian locale`() {
    val previous = Locale.getDefault()
    Locale.setDefault(Locale.forLanguageTag("fa-IR"))
    try {
      assertEquals("000007.png", GifSplitRepository.frameFileName(7))
    } finally {
      Locale.setDefault(previous)
    }
  }
}
