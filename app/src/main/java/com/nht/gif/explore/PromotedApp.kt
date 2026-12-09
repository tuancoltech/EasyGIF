package com.nht.gif.explore

/**
 * One app offered on the "Explore more apps" screen.
 *
 * Instances come from [PromotedAppsParser], which guarantees that [packageId] and [title] are not
 * blank.
 *
 * @property packageId Google Play application ID.
 * @property title Name shown under the icon.
 * @property iconUrl Address of the icon image, or empty when the entry has none. It is not
 *   validated; the app blocks cleartext traffic, so only an HTTPS address can load.
 */
data class PromotedApp(
  val packageId: String,
  val title: String,
  val iconUrl: String,
)
