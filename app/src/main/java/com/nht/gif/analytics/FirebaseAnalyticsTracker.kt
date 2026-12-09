package com.nht.gif.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * [Analytics] backed by Firebase Analytics.
 *
 * @param context any context; Firebase keeps only the application context.
 */
class FirebaseAnalyticsTracker(context: Context) : Analytics {
  private val firebaseAnalytics = FirebaseAnalytics.getInstance(context)

  override fun track(event: AnalyticsEvent) {
    val bundle = Bundle()
    event.params.forEach { (key, value) -> bundle.putString(key, value) }
    firebaseAnalytics.logEvent(event.name, bundle)
  }
}
