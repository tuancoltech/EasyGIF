package com.nht.gif.review

import android.app.Activity
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import com.google.android.play.core.review.ReviewManagerFactory
import com.nht.gif.toolbox.Toolbox.logRed
import kotlin.coroutines.cancellation.CancellationException

/** [ReviewRequester] backed by the Google Play In-App Review API. */
class PlayReviewRequester : ReviewRequester {
  override suspend fun request(activity: Activity): Boolean =
    try {
      val manager = ReviewManagerFactory.create(activity)
      manager.launchReview(activity, manager.requestReview())
      true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      logRed("reviewRequestFailed", e)
      false
    }
}
