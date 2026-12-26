package com.nht.gif.analytics

/** How a file entered the app, so reports can show which entry points people use. */
enum class ImportSource {
  /** Chosen in a file or photo picker opened from the app. */
  PICKER,

  /** Sent to the app from another app, through "Share" or "Open with". */
  SHARE,

  /** Dragged and dropped onto one of the app's cards. */
  DROP,
}

/** The kind of file that was imported. */
enum class MediaType {
  VIDEO,
  GIF,

  /** A still image, which for now means a Motion Photo. */
  PHOTO,
}

/** The file format an export produces. */
enum class ExportFormat {
  GIF,

  /** Animated WebP. */
  WEBP,
  MP4,
}

/**
 * A product analytics event the app can report.
 *
 * Sealed so that every event and its wire format are declared in one place.
 */
sealed interface AnalyticsEvent {
  /** Name sent to the backend: `snake_case`, at most 40 characters (a Google Analytics limit). */
  val name: String

  /** String parameters sent with the event; empty when the event has none. */
  val params: Map<String, String>

  /** The user opened the "Explore more apps" list. */
  data object ExploreAppsOpened : AnalyticsEvent {
    override val name = "explore_apps_opened"
    override val params = emptyMap<String, String>()
  }

  /** A file from [source] was copied into the app and is ready to edit. */
  data class ImportCompleted(val source: ImportSource, val type: MediaType) : AnalyticsEvent {
    override val name = "import_completed"
    override val params = mapOf("source" to source.wireValue, "type" to type.wireValue)
  }

  /** The user started an export to [format]. */
  data class ExportStarted(val format: ExportFormat) : AnalyticsEvent {
    override val name = "export_started"
    override val params = format.asParams()
  }

  /** An export to [format] finished and its output was saved. */
  data class ExportSucceeded(val format: ExportFormat) : AnalyticsEvent {
    override val name = "export_succeeded"
    override val params = format.asParams()
  }

  /** An export to [format] ended in an error; a cancellation by the user is not a failure. */
  data class ExportFailed(val format: ExportFormat) : AnalyticsEvent {
    override val name = "export_failed"
    override val params = format.asParams()
  }

  /** The user chose to share a saved [format] file. */
  data class FileShared(val format: ExportFormat) : AnalyticsEvent {
    override val name = "file_shared"
    override val params = format.asParams()
  }
}

/** The spelling of an enum entry as reports see it, independent of the device language. */
private val Enum<*>.wireValue: String
  get() = name.lowercase()

/** The parameters shared by every event that is described by its format alone. */
private fun ExportFormat.asParams() = mapOf("format" to wireValue)
