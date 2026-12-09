package com.nht.gif.explore

/**
 * Thin seam over Firebase Remote Config, so the promoted-apps logic can be tested without the SDK.
 *
 * Only the `promoted_apps` parameter is exposed. All members are safe to call from any thread.
 */
interface RemoteConfigGateway {

  /**
   * Fetches the latest values from the backend, honoring the minimum fetch interval, and activates
   * them.
   *
   * Suspends until the fetch ends; the caller decides how long to wait. May throw on network or
   * Firebase errors, so callers must catch them and rethrow [kotlinx.coroutines.CancellationException].
   *
   * @return `true` if new values were activated.
   */
  suspend fun fetchAndActivate(): Boolean

  /**
   * Returns the JSON text of `promoted_apps` as Remote Config resolves it now: the last activated
   * remote value, otherwise the registered default, otherwise an empty string. Never throws.
   */
  fun activatedJson(): String

  /**
   * Returns the JSON text of `promoted_apps` from the defaults bundled with the app, or an empty
   * string when there is none. Never throws.
   */
  fun defaultJson(): String

  companion object {
    /** Remote Config key that holds the promoted-apps JSON array. */
    const val KEY_PROMOTED_APPS = "promoted_apps"
  }
}
