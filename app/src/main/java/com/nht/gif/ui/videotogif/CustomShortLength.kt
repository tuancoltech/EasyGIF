package com.nht.gif.ui.videotogif

/** Short-side pixel count used when the custom resolution field holds no usable number. */
private const val DEFAULT_CUSTOM_SHORT_LENGTH = 240

/**
 * Converts the custom resolution field's [text] into a short-side pixel count.
 *
 * The text is user input, so parsing never throws: anything that is not a positive whole number
 * yields 240. Odd numbers are rounded up because FFmpeg's scale filter needs even dimensions. The
 * result is not limited to the crop size, so the caller must clamp it.
 */
internal fun parseCustomShortLength(text: String): Int {
  val value = text.toIntOrNull()?.takeIf { it > 0 } ?: DEFAULT_CUSTOM_SHORT_LENGTH
  return value + value % 2
}
