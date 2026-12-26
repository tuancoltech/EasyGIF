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

  @Test
  fun `import completed is sent as import_completed with its source and type`() {
    val event = AnalyticsEvent.ImportCompleted(ImportSource.SHARE, MediaType.GIF)

    assertEquals("import_completed", event.name)
    assertEquals(mapOf("source" to "share", "type" to "gif"), event.params)
  }

  @Test
  fun `export started is sent as export_started with its format`() {
    val event = AnalyticsEvent.ExportStarted(ExportFormat.GIF)

    assertEquals("export_started", event.name)
    assertEquals(mapOf("format" to "gif"), event.params)
  }

  @Test
  fun `export succeeded is sent as export_succeeded with its format`() {
    val event = AnalyticsEvent.ExportSucceeded(ExportFormat.WEBP)

    assertEquals("export_succeeded", event.name)
    assertEquals(mapOf("format" to "webp"), event.params)
  }

  @Test
  fun `export failed is sent as export_failed with its format`() {
    val event = AnalyticsEvent.ExportFailed(ExportFormat.MP4)

    assertEquals("export_failed", event.name)
    assertEquals(mapOf("format" to "mp4"), event.params)
  }

  @Test
  fun `file shared is sent as file_shared with its format`() {
    val event = AnalyticsEvent.FileShared(ExportFormat.GIF)

    assertEquals("file_shared", event.name)
    assertEquals(mapOf("format" to "gif"), event.params)
  }

  @Test
  fun `every import source and media type is sent in lowercase`() {
    ImportSource.entries.forEach { source ->
      MediaType.entries.forEach { type ->
        assertEquals(
          mapOf("source" to source.name.lowercase(), "type" to type.name.lowercase()),
          AnalyticsEvent.ImportCompleted(source, type).params,
        )
      }
    }
  }

  @Test
  fun `no event name exceeds the 40 character limit`() {
    val events = listOf(
      AnalyticsEvent.ExploreAppsOpened,
      AnalyticsEvent.ImportCompleted(ImportSource.PICKER, MediaType.VIDEO),
      AnalyticsEvent.ExportStarted(ExportFormat.GIF),
      AnalyticsEvent.ExportSucceeded(ExportFormat.GIF),
      AnalyticsEvent.ExportFailed(ExportFormat.GIF),
      AnalyticsEvent.FileShared(ExportFormat.GIF),
    )

    events.forEach { assertTrue(it.name, it.name.length <= 40) }
  }
}
