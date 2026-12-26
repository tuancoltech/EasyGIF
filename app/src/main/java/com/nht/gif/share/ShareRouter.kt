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
  /**
   * Returns the destination for [mimeType], ignoring letter case.
   *
   * Only the type is inspected: a [SharedDestination.MOTION_PHOTO] result may still turn out to be
   * an ordinary JPEG, which the import screen rejects. A `null` or unknown type is
   * [SharedDestination.UNSUPPORTED].
   */
  fun route(mimeType: String?): SharedDestination {
    val type = mimeType?.lowercase() ?: return SharedDestination.UNSUPPORTED
    return when {
      type.startsWith("video/") -> SharedDestination.VIDEO
      type == "image/gif" -> SharedDestination.GIF
      type == "image/jpeg" -> SharedDestination.MOTION_PHOTO
      else -> SharedDestination.UNSUPPORTED
    }
  }
}
