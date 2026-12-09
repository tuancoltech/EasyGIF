package com.nht.gif

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import com.nht.gif.analytics.Analytics
import com.nht.gif.analytics.FirebaseAnalyticsTracker
import com.nht.gif.analytics.FirebaseConsent
import com.nht.gif.toolbox.NotificationHelper

class MyApplication : Application() {
  override fun onCreate() {
    super.onCreate()
    appContext = applicationContext
    FirebaseConsent.apply(this, MySettings.eulaAccepted)
    NotificationHelper.createChannel(this)
  }

  companion object {
    @SuppressLint("StaticFieldLeak")
    lateinit var appContext: Context

    /** The process-wide [Analytics] sink, created on first use; read it only after [onCreate]. */
    val analytics: Analytics by lazy { FirebaseAnalyticsTracker(appContext) }
  }
}
