package com.nht.gif.share

/** Where a file shared to or opened with the app should go. */
enum class SharedDestination {
  /** The video editor. */
  VIDEO,

  /** The choice between GIF split and GIF to video. */
  GIF,

  /** Motion Photo import. */
  MOTION_PHOTO,

  /** No screen can handle the file. */
  UNSUPPORTED,
}

/**
 * Picks the destination for an incoming file from its MIME type.
 *
 * Kept free of Android types so the routing rules can be unit tested.
 */
object ShareRouter {
  /** MIME types of the photos that can be Motion Photos, in lowercase. */
  val MOTION_PHOTO_TYPES = listOf("image/jpeg", "image/heic", "image/heif")

  /**
   * Returns the destination for [mimeType], ignoring letter case.
   *
   * Only the type is inspected: a [SharedDestination.MOTION_PHOTO] result may still turn out to be
   * a still photo, which the import screen rejects. A `null` or unknown type is
   * [SharedDestination.UNSUPPORTED].
   */
  fun route(mimeType: String?): SharedDestination {
    val type = mimeType?.lowercase() ?: return SharedDestination.UNSUPPORTED
    return when {
      type.startsWith("video/") -> SharedDestination.VIDEO
      type == "image/gif" -> SharedDestination.GIF
      type in MOTION_PHOTO_TYPES -> SharedDestination.MOTION_PHOTO
      else -> SharedDestination.UNSUPPORTED
    }
  }
}
