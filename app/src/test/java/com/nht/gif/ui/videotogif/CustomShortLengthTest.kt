package com.nht.gif.ui.videotogif

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Verifies [parseCustomShortLength] with valid numbers and with text that is not a positive whole
 * number, which must fall back to the default instead of throwing.
 */
class CustomShortLengthTest {

  @Test
  fun `even number is returned unchanged`() = assertEquals(320, parseCustomShortLength("320"))

  @Test
  fun `odd number rounds up to the next even number`() =
    assertEquals(322, parseCustomShortLength("321"))

  @Test
  fun `empty text falls back to 240`() = assertEquals(240, parseCustomShortLength(""))

  @Test
  fun `zero falls back to 240`() = assertEquals(240, parseCustomShortLength("0"))

  @Test
  fun `negative number falls back to 240`() = assertEquals(240, parseCustomShortLength("-5"))

  @Test
  fun `text with symbols falls back to 240`() =
    listOf("-", "*", "#", "+", ".", " ", "12-", "3 4", "1.5").forEach {
      assertEquals("input: '$it'", 240, parseCustomShortLength(it))
    }
}
