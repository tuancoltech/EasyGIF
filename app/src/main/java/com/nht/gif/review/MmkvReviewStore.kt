package com.nht.gif.review

import com.nht.gif.MySettings

/** [ReviewStore] saved with the app's other preferences in [MySettings]. */
object MmkvReviewStore : ReviewStore {
  override var successCount by MySettings::reviewSuccessCount

  override var lastRequestedAtMillis by MySettings::reviewLastRequestedAtMillis
}
