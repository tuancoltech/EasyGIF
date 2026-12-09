package com.nht.gif.explore

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import com.nht.gif.BuildConfig
import com.nht.gif.R
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import org.xmlpull.v1.XmlPullParser

/**
 * [RemoteConfigGateway] backed by Firebase Remote Config.
 *
 * The only class that touches the Remote Config SDK. On creation it sets a 5-second fetch timeout
 * (to match the repository's wait), removes the minimum fetch interval in debug builds so that edits
 * in the Firebase console show up at once (release builds keep the SDK default), and registers
 * `res/xml/remote_config_defaults.xml` as the in-app defaults.
 *
 * @param context any context; only its application context is kept.
 */
class FirebaseRemoteConfigGateway(context: Context) : RemoteConfigGateway {
  private val appContext = context.applicationContext
  private val remoteConfig = FirebaseRemoteConfig.getInstance().apply {
    val settings = FirebaseRemoteConfigSettings.Builder()
      .setFetchTimeoutInSeconds(FETCH_TIMEOUT_SECONDS)
      .apply { if (BuildConfig.DEBUG) setMinimumFetchIntervalInSeconds(0) }
      .build()
    setConfigSettingsAsync(settings)
    setDefaultsAsync(R.xml.remote_config_defaults)
  }

  override suspend fun fetchAndActivate(): Boolean = remoteConfig.fetchAndActivate().await()

  override fun activatedJson(): String = remoteConfig.getString(RemoteConfigGateway.KEY_PROMOTED_APPS)

  /**
   * Reads the value from the bundled XML itself, because Remote Config offers no way to read a
   * default once a remote value has been activated. The XML parser decodes entities such as `&amp;`.
   */
  override fun defaultJson(): String =
    try {
      readBundledDefault(RemoteConfigGateway.KEY_PROMOTED_APPS)
    } catch (_: Exception) {
      ""
    }

  private fun readBundledDefault(key: String): String {
    appContext.resources.getXml(R.xml.remote_config_defaults).use { parser ->
      var currentKey = ""
      var event = parser.eventType
      while (event != XmlPullParser.END_DOCUMENT) {
        if (event == XmlPullParser.START_TAG) {
          when (parser.name) {
            "key" -> currentKey = parser.nextText().trim()
            "value" -> {
              val value = parser.nextText()
              if (currentKey == key) return value
            }
          }
        }
        event = parser.next()
      }
    }
    return ""
  }

  private companion object {
    const val FETCH_TIMEOUT_SECONDS = 5L
  }
}

/**
 * Suspends until this Play services task ends. A failed task throws its exception; a task that is
 * cancelled or has no exception throws [IllegalStateException], which is deliberately not a
 * `CancellationException`, so the caller does not mistake it for its own cancellation.
 */
private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
  addOnCompleteListener { task ->
    if (task.isSuccessful) {
      continuation.resume(task.result)
    } else {
      continuation.resumeWithException(task.exception ?: IllegalStateException("Task did not complete"))
    }
  }
}
