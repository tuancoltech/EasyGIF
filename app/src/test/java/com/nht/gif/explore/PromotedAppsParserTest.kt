package com.nht.gif.explore

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Verifies how [PromotedAppsParser] reads the hand-edited promoted-apps list, using literal JSON so
 * that each case shows the input as it would be typed in the Firebase console.
 */
class PromotedAppsParserTest {

  /** Parses [json] as the release build would, unless another [host] is given. */
  private fun parse(json: String, host: String = "com.nht.gif") = PromotedAppsParser.parse(json, host)

  /** Package IDs of the entries that survive parsing, in order. */
  private fun ids(json: String, host: String = "com.nht.gif") = parse(json, host).map { it.packageId }

  @Test
  fun `reads every field of an entry`() {
    val json = """[{"packageId": "a.one", "title": "One", "iconUrl": "https://example.com/1.png"}]"""

    assertEquals(listOf(PromotedApp("a.one", "One", "https://example.com/1.png")), parse(json))
  }

  @Test
  fun `blank input gives an empty list`() {
    assertEquals(emptyList<PromotedApp>(), parse(""))
    assertEquals(emptyList<PromotedApp>(), parse("  \n "))
  }

  @Test
  fun `malformed JSON gives an empty list`() {
    assertEquals(emptyList<PromotedApp>(), parse("not json"))
    assertEquals(emptyList<PromotedApp>(), parse("""[{"packageId": "a.one", """))
  }

  @Test
  fun `root that is not an array gives an empty list`() {
    assertEquals(emptyList<PromotedApp>(), parse("""{"packageId": "a.one", "title": "One"}"""))
  }

  @Test
  fun `element that is not an object is skipped`() {
    assertEquals(listOf("a.one"), ids("""["text", 7, null, [], {"packageId": "a.one", "title": "One"}]"""))
  }

  @Test
  fun `entry with a missing or blank package id is skipped`() {
    assertEquals(emptyList<String>(), ids("""[{"title": "One"}, {"packageId": " ", "title": "Two"}]"""))
  }

  @Test
  fun `entry with a missing or blank title is skipped`() {
    assertEquals(emptyList<String>(), ids("""[{"packageId": "a.one"}, {"packageId": "a.two", "title": " "}]"""))
  }

  @Test
  fun `field that is not a string counts as missing`() {
    val json = """[
      {"packageId": null, "title": "One"},
      {"packageId": "a.two", "title": 2},
      {"packageId": "a.three", "title": "Three", "iconUrl": null}
    ]"""

    assertEquals(listOf(PromotedApp("a.three", "Three", "")), parse(json))
  }

  @Test
  fun `entry without an icon keeps an empty icon url`() {
    assertEquals(listOf(PromotedApp("a.one", "One", "")), parse("""[{"packageId": "a.one", "title": "One"}]"""))
  }

  @Test
  fun `values are trimmed`() {
    val json = """[{"packageId": " a.one ", "title": "  One  ", "iconUrl": " https://example.com/1.png "}]"""

    assertEquals(listOf(PromotedApp("a.one", "One", "https://example.com/1.png")), parse(json))
  }

  @Test
  fun `host app is removed whether the host or the entry is a debug build`() {
    val json = """[
      {"packageId": "com.nht.gif", "title": "Release"},
      {"packageId": "com.nht.gif.debug", "title": "Debug"},
      {"packageId": "com.nht.gif.pro", "title": "Another app"}
    ]"""

    assertEquals(listOf("com.nht.gif.pro"), ids(json, host = "com.nht.gif"))
    assertEquals(listOf("com.nht.gif.pro"), ids(json, host = "com.nht.gif.debug"))
  }

  @Test
  fun `first of two entries with the same package id is kept`() {
    val json = """[{"packageId": "a.one", "title": "First"}, {"packageId": " a.one", "title": "Second"}]"""

    assertEquals(listOf("First"), parse(json).map { it.title })
  }

  @Test
  fun `array order is preserved`() {
    val json = """[{"packageId": "c", "title": "C"}, {"packageId": "a", "title": "A"}, {"packageId": "b", "title": "B"}]"""

    assertEquals(listOf("c", "a", "b"), ids(json))
  }
}
