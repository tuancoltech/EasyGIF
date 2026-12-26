package com.nht.gif.review

/** The history [ReviewPolicy] needs, kept across app restarts. */
interface ReviewStore {
  /** Exports that have finished successfully; 0 on a new install. */
  var successCount: Int

  /** When a rating prompt was last requested, in milliseconds since the Unix epoch, or `null` if never. */
  var lastRequestedAtMillis: Long?
}
