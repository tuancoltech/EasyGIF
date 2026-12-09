package com.nht.gif.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies the wire format of each [AnalyticsEvent], which reports depend on and which therefore
 * must not change by accident.
 */
class AnalyticsEventTest {

  @Test
  fun `explore apps opened is sent as explore_apps_opened`() {
    assertEquals("explore_apps_opened", AnalyticsEvent.ExploreAppsOpened.name)
  }

  @Test
  fun `explore apps opened has no parameters`() {
    assertTrue(AnalyticsEvent.ExploreAppsOpened.params.isEmpty())
  }
}
