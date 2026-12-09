package com.nht.gif.explore

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * [PromotedAppsRepository] backed by Remote Config.
 *
 * Loading must never keep the user waiting for long or show an empty screen without need (AC-T4,
 * AC-D3). So it tries a fresh fetch for at most [fetchTimeoutMs], then takes the list Remote Config
 * resolves: the freshly activated one, or the one cached from an earlier session. When that has no
 * usable entry, it falls back to the list bundled with the app. A failed or late fetch therefore
 * never hides a cached list.
 *
 * @param gateway Remote Config access.
 * @param hostPackageId application ID of the running app, whose own entry is not listed.
 * @param fetchTimeoutMs how long to wait for the fetch, in milliseconds.
 * @param ioDispatcher dispatcher that runs the fetch and the parsing.
 */
class RemoteConfigPromotedAppsRepository(
  private val gateway: RemoteConfigGateway,
  private val hostPackageId: String,
  private val fetchTimeoutMs: Long = 5_000,
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : PromotedAppsRepository {

  override suspend fun getPromotedApps(): List<PromotedApp> =
    withContext(ioDispatcher) {
      withTimeoutOrNull(fetchTimeoutMs) { fetchIgnoringFailure() }
      parse(gateway.activatedJson()).ifEmpty { parse(gateway.defaultJson()) }
    }

  /**
   * Fetches new values and drops any error, since the caller can still use the cached list.
   * Cancellation, including the timeout, is rethrown so that it is not mistaken for a failure.
   */
  private suspend fun fetchIgnoringFailure() {
    try {
      gateway.fetchAndActivate()
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      // Offline or backend trouble: fall back to the cached or bundled list.
    }
  }

  private fun parse(json: String) = PromotedAppsParser.parse(json, hostPackageId)
}
