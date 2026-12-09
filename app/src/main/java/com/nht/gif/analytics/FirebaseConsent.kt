package com.nht.gif.analytics

import android.content.Context
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.nht.gif.BuildConfig

/**
 * Turns Firebase Analytics and Crashlytics collection on or off.
 *
 * The app may collect nothing until the user has accepted the current agreement, so the manifest
 * starts both SDKs disabled and [apply] is the only code that enables them.
 */
object FirebaseConsent {
  /**
   * Enables collection when [eulaAccepted] is true in a release build, and disables it otherwise.
   *
   * Idempotent. Both SDKs persist the setting across process restarts.
   */
  fun apply(context: Context, eulaAccepted: Boolean) {
    val enabled = eulaAccepted && !BuildConfig.DEBUG
    FirebaseAnalytics.getInstance(context).setAnalyticsCollectionEnabled(enabled)
    FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(enabled)
  }
}
