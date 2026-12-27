package com.nht.gif.share

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Verifies which destination [ShareRouter] picks for the MIME type of a shared or opened file.
 */
class ShareRouterTest {

  @Test
  fun `any video type goes to the video editor`() {
    listOf("video/mp4", "video/webm", "video/*").forEach {
      assertEquals(it, SharedDestination.VIDEO, ShareRouter.route(it))
    }
  }

  @Test
  fun `a GIF goes to the GIF destination`() {
    assertEquals(SharedDestination.GIF, ShareRouter.route("image/gif"))
  }

  @Test
  fun `a JPEG goes to Motion Photo import`() {
    assertEquals(SharedDestination.MOTION_PHOTO, ShareRouter.route("image/jpeg"))
  }

  @Test
  fun `a HEIC or HEIF photo goes to Motion Photo import`() {
    listOf("image/heic", "image/heif", "Image/HEIC").forEach {
      assertEquals(it, SharedDestination.MOTION_PHOTO, ShareRouter.route(it))
    }
  }

  @Test
  fun `matching ignores letter case`() {
    assertEquals(SharedDestination.VIDEO, ShareRouter.route("VIDEO/MP4"))
    assertEquals(SharedDestination.GIF, ShareRouter.route("Image/GIF"))
  }

  @Test
  fun `other types are unsupported`() {
    listOf("image/png", "image/webp", "image/*", "text/plain", "audio/mpeg", "").forEach {
      assertEquals(it, SharedDestination.UNSUPPORTED, ShareRouter.route(it))
    }
  }

  @Test
  fun `a missing type is unsupported`() {
    assertEquals(SharedDestination.UNSUPPORTED, ShareRouter.route(null))
  }
}
