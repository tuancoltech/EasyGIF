package com.nht.gif.review

import android.app.Activity

/** Asks the store to show its rating prompt. */
interface ReviewRequester {
  /**
   * Runs the rating flow over [activity]. Call on the main thread.
   *
   * @return true when the flow completed, which does not mean a prompt was shown or a rating
   * given; false on any store error. Only coroutine cancellation is thrown.
   */
  suspend fun request(activity: Activity): Boolean
}
