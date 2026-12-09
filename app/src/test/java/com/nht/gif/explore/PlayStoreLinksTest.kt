package com.nht.gif.explore

import org.junit.Assert.assertEquals
import org.junit.Test

/** Verifies the addresses [playStoreMarketUrl] and [playStoreWebUrl] build for a package ID. */
class PlayStoreLinksTest {

  @Test
  fun `market address opens the listing in the Play Store app`() {
    assertEquals("market://details?id=com.easysoft.standby", playStoreMarketUrl("com.easysoft.standby"))
  }

  @Test
  fun `web address opens the listing on the Play Store site`() {
    assertEquals(
      "https://play.google.com/store/apps/details?id=com.easysoft.standby",
      playStoreWebUrl("com.easysoft.standby"),
    )
  }

  @Test
  fun `characters that could change the address are encoded`() {
    assertEquals("market://details?id=a%26b%3Dc%23d+e", playStoreMarketUrl("a&b=c#d e"))
    assertEquals(
      "https://play.google.com/store/apps/details?id=a%26b%3Dc%23d+e",
      playStoreWebUrl("a&b=c#d e"),
    )
  }
}
