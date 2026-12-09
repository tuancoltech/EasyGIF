package com.nht.gif.analytics

/**
 * A destination for product analytics events.
 *
 * Keeps analytics SDK types out of the screens that report events, and lets tests substitute a fake.
 */
interface Analytics {
  /**
   * Records one occurrence of [event].
   *
   * Safe to call from any thread, does not block and does not throw. Nothing is recorded while
   * collection is turned off (see [FirebaseConsent]).
   */
  fun track(event: AnalyticsEvent)
}
