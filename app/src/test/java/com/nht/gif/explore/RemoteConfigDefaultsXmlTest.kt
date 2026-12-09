package com.nht.gif.explore

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies the bundled `remote_config_defaults.xml`, the list shown on a first install without a
 * network. It is edited by hand, so a typo that [PromotedAppsParser] would silently drop must be
 * caught here, by reading the file from the source tree with a plain JVM XML parser.
 */
class RemoteConfigDefaultsXmlTest {

  /** The `promoted_apps` value as the XML parser decodes it, e.g. `&amp;` already turned into `&`. */
  private val json: String by lazy {
    val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
      .parse(File("src/main/res/xml/remote_config_defaults.xml"))
    val entries = document.getElementsByTagName("entry")
    (0 until entries.length)
      .map { entries.item(it) as org.w3c.dom.Element }
      .first { it.getElementsByTagName("key").item(0).textContent == RemoteConfigGateway.KEY_PROMOTED_APPS }
      .getElementsByTagName("value").item(0).textContent
  }

  @Test
  fun `every entry is valid and none is dropped by the parser`() {
    val raw = JSONArray(json).length()

    assertEquals(8, raw)
    assertEquals(raw, PromotedAppsParser.parse(json, "not.the.host").size)
  }

  @Test
  fun `host app is the only entry removed`() {
    val shown = PromotedAppsParser.parse(json, "com.nht.gif.debug").map { it.packageId }

    assertEquals(7, shown.size)
    assertTrue("com.nht.gif" !in shown)
  }

  @Test
  fun `ampersands in titles are decoded`() {
    val titles = PromotedAppsParser.parse(json, "not.the.host").map { it.title }

    assertTrue("StandBy: Clock & Screen Saver" in titles)
    assertTrue(titles.none { "&amp;" in it })
  }

  @Test
  fun `every icon is an https address`() {
    val icons = PromotedAppsParser.parse(json, "not.the.host").map { it.iconUrl }

    assertTrue(icons.all { it.startsWith("https://") })
  }
}
