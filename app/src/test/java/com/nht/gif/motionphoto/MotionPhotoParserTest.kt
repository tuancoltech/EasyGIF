package com.nht.gif.motionphoto

import java.nio.ByteBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Verifies where [MotionPhotoParser] finds the video appended to a Motion Photo, using small
 * synthetic files built from JPEG markers and MP4-style boxes.
 */
class MotionPhotoParserTest {

  @Test
  fun `a JPEG followed by a video of any brand is a Motion Photo`() {
    listOf("mp42", "isom", "iso2", "avc1", "qt  ").forEach { brand ->
      assertEquals(brand, jpeg().size, MotionPhotoParser.findVideoStart(jpeg() + video(brand)))
    }
  }

  @Test
  fun `the video inside the mpvd box of a HEIC file is found`() {
    val bytes = heic() + box("mpvd", video("mp42"))

    assertEquals(heic().size + BOX_HEADER_SIZE, MotionPhotoParser.findVideoStart(bytes))
  }

  @Test
  fun `a still JPEG has no video`() {
    assertNull(MotionPhotoParser.findVideoStart(jpeg()))
  }

  @Test
  fun `the header of a still HEIC is not taken for a video`() {
    assertNull(MotionPhotoParser.findVideoStart(heic()))
  }

  @Test
  fun `the letters ftyp without a box around them are skipped`() {
    val still = jpeg() + ascii("ftypmp42") + jpeg()

    assertNull(MotionPhotoParser.findVideoStart(still))
    assertEquals(still.size, MotionPhotoParser.findVideoStart(still + video("mp42")))
  }

  @Test
  fun `an ftyp box with no box after it is skipped`() {
    val still = jpeg() + ftyp("mp42") + ByteArray(BOX_HEADER_SIZE)

    assertNull(MotionPhotoParser.findVideoStart(still))
  }

  @Test
  fun `truncated and tiny inputs have no video`() {
    listOf(ByteArray(0), ByteArray(3), ascii("ftyp"), jpeg() + video("mp42").copyOf(10)).forEach {
      assertNull(MotionPhotoParser.findVideoStart(it))
    }
  }

  /** A stand-in for a still JPEG: the start marker, filler and the end marker. */
  private fun jpeg() = byteArrayOf(0xFF.toByte(), 0xD8.toByte()) + ByteArray(64) +
    byteArrayOf(0xFF.toByte(), 0xD9.toByte())

  /** A stand-in for a still HEIC: its own `ftyp` box followed by a `meta` box. */
  private fun heic() = ftyp("heic") + box("meta", ByteArray(32))

  /** A stand-in for a video: an `ftyp` box with [brand] followed by a `moov` box. */
  private fun video(brand: String) = ftyp(brand) + box("moov", ByteArray(16))

  /** An `ftyp` box whose major brand and only compatible brand are [brand]. */
  private fun ftyp(brand: String) = box("ftyp", ascii(brand) + ByteArray(4) + ascii(brand))

  /** A box of [type]: its big-endian total size, its type, then [payload]. */
  private fun box(type: String, payload: ByteArray) =
    ByteBuffer.allocate(4).putInt(BOX_HEADER_SIZE + payload.size).array() + ascii(type) + payload

  private fun ascii(text: String) = text.toByteArray(Charsets.US_ASCII)

  private companion object {
    /** Bytes taken by a box's size and type fields. */
    const val BOX_HEADER_SIZE = 8
  }
}
