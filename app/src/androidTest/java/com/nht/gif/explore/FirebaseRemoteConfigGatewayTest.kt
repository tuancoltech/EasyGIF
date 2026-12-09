package com.nht.gif.explore

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nht.gif.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies on a device that [FirebaseRemoteConfigGateway.defaultJson] reads the bundled XML through
 * Android's own resource parser, which JVM tests cannot reach. Needs no network.
 */
@RunWith(AndroidJUnit4::class)
class FirebaseRemoteConfigGatewayTest {

  /** Default list as the app reads it, parsed with the installed app's own application ID. */
  private val apps by lazy {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val json = FirebaseRemoteConfigGateway(context).defaultJson()
    PromotedAppsParser.parse(json, BuildConfig.APPLICATION_ID)
  }

  @Test
  fun defaultJsonParsesToSevenAppsWithoutTheHost() {
    assertEquals(7, apps.size)
    assertFalse(apps.any { it.packageId == "com.nht.gif" })
  }

  @Test
  fun defaultJsonKeepsPlainAmpersands() {
    assertTrue(apps.any { it.title == "StandBy: Clock & Screen Saver" })
    assertTrue(apps.none { "&amp;" in it.title })
  }
}
