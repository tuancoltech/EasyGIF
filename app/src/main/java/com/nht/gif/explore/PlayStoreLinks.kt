package com.nht.gif.explore

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import java.net.URLEncoder

/**
 * Returns the address that opens the Google Play listing of [packageId] in the Play Store app.
 *
 * [packageId] comes from a list that is edited remotely, so it is encoded and cannot add other
 * parts to the address.
 */
internal fun playStoreMarketUrl(packageId: String) = "market://details?id=${URLEncoder.encode(packageId, "UTF-8")}"

/** Returns the address of the Google Play listing of [packageId] on the Play Store site, encoded like [playStoreMarketUrl]. */
internal fun playStoreWebUrl(packageId: String) =
  "https://play.google.com/store/apps/details?id=${URLEncoder.encode(packageId, "UTF-8")}"

/**
 * Opens the Google Play listing of [packageId], in the Play Store app when there is one and in a
 * browser otherwise. When neither can be opened, nothing happens. Never throws.
 *
 * Call it with an Activity as the receiver and on the main thread: no new-task flag is added, and
 * the listing opens without leaving the Play Store in the back stack of this app.
 */
fun Context.openPlayStoreListing(packageId: String) {
  val market = Intent(Intent.ACTION_VIEW, playStoreMarketUrl(packageId).toUri())
    .addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
  try {
    startActivity(market)
  } catch (_: Exception) {
    try {
      startActivity(Intent(Intent.ACTION_VIEW, playStoreWebUrl(packageId).toUri()))
    } catch (_: Exception) {
      // No Play Store and no browser: there is nothing else to try.
    }
  }
}
