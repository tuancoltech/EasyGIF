package com.nht.gif.explore

/**
 * Source of the apps offered on the "Explore more apps" screen.
 *
 * Exists so the screen's ViewModel can be tested with a fake instead of Firebase.
 */
interface PromotedAppsRepository {

  /**
   * Returns the apps to show, in display order. The list is empty when nothing usable is available.
   *
   * Safe to call from the main thread: the work moves to another dispatcher. Never throws, except
   * [kotlinx.coroutines.CancellationException] when the caller is cancelled.
   */
  suspend fun getPromotedApps(): List<PromotedApp>
}
