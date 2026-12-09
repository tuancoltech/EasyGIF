package com.nht.gif.analytics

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
}
