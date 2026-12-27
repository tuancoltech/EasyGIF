package com.nht.gif.motionphoto

/**
 * Finds the video embedded in a Motion Photo.
 *
 * Cameras append an MP4 or QuickTime file to a still image and differ in the brand they write and in
 * the metadata that describes it, so the video is recognized by the structure of its first box. Kept
 * free of Android types so it can be unit tested.
 */
object MotionPhotoParser {

  /** Bytes taken by a box's size and type fields. */
  private const val BOX_HEADER_SIZE = 8

  /** Smallest `ftyp` box with a compatible brand: header, major brand, version and that brand. */
  private const val MIN_FTYP_SIZE = 16

  /** Upper bound that rules out chance matches; real `ftyp` boxes hold only a few brands. */
  private const val MAX_FTYP_SIZE = 256

  /**
   * Returns the offset in [bytes] where the embedded video starts, or `null` if there is none.
   *
   * The video is the first `ftyp` box above offset 0 that has a plausible size and brand and is
   * followed by another box. A box at offset 0 belongs to the file itself, as in a HEIC photo.
   * Never throws, whatever the input.
   */
  fun findVideoStart(bytes: ByteArray): Int? =
    (1..bytes.size - MIN_FTYP_SIZE - BOX_HEADER_SIZE).firstOrNull { isVideoStart(bytes, it) }

  /** Whether a video's `ftyp` box starts at [start]; the caller keeps the fixed fields in range. */
  private fun isVideoStart(bytes: ByteArray, start: Int): Boolean {
    // Checked first: it rejects almost every offset without further work.
    if (!hasType(bytes, start + 4, "ftyp")) return false
    val size = readInt(bytes, start)
    if (size !in MIN_FTYP_SIZE..MAX_FTYP_SIZE || size % 4 != 0) return false
    val next = start + size
    return next <= bytes.size - BOX_HEADER_SIZE &&
      isPrintable(bytes, start + BOX_HEADER_SIZE) &&
      isPrintable(bytes, next + 4)
  }

  private fun hasType(bytes: ByteArray, offset: Int, type: String) =
    type.indices.all { bytes[offset + it] == type[it].code.toByte() }

  /** Whether the four bytes at [offset] are printable ASCII, as box types and brands are. */
  private fun isPrintable(bytes: ByteArray, offset: Int) =
    (offset until offset + 4).all { bytes[it] in 0x20..0x7E }

  /** The big-endian 32-bit integer at [offset]. */
  private fun readInt(bytes: ByteArray, offset: Int) =
    (offset until offset + 4).fold(0) { value, i -> (value shl 8) or (bytes[i].toInt() and 0xFF) }
}
