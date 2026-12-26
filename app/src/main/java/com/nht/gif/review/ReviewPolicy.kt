package com.nht.gif.review

import java.util.concurrent.TimeUnit

/**
 * Decides whether it is a good moment to ask the user to rate the app.
 *
 * The prompt waits until the app has proven useful more than once, and is spaced out so that
 * frequent users are not asked repeatedly. Google Play applies its own quota on top of this.
 */
class ReviewPolicy {
  /**
   * Returns whether a rating prompt is due.
   *
   * True from the second successful export, provided no request was made yet or the last one is at
   * least 30 days old. A [lastRequestedAtMillis] after [nowMillis], which happens when the device
   * clock is moved back, counts as recent and returns false. All times are in milliseconds since
   * the Unix epoch.
   *
   * @param successCount exports that have finished successfully.
   */
  fun isDue(successCount: Int, lastRequestedAtMillis: Long?, nowMillis: Long): Boolean =
    successCount >= MIN_SUCCESS_COUNT &&
      (lastRequestedAtMillis == null || nowMillis - lastRequestedAtMillis >= MIN_INTERVAL_MILLIS)

  private companion object {
    const val MIN_SUCCESS_COUNT = 2
    val MIN_INTERVAL_MILLIS = TimeUnit.DAYS.toMillis(30)
  }
}
