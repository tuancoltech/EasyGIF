package com.nht.gif.explore

import org.json.JSONArray
import org.json.JSONObject

/**
 * Turns the JSON of the promoted-apps list into the entries to show.
 *
 * The list is edited by hand in the Firebase console, so a mistake there must cost at most the
 * faulty entry and never crash the app.
 */
object PromotedAppsParser {

  private const val DEBUG_SUFFIX = ".debug"

  /**
   * Returns the usable entries of [json] in array order.
   *
   * An entry is dropped when it is not an object, when `packageId` or `title` is not a non-blank
   * string, when it is the host app (release or debug build), or when an earlier entry has the same
   * `packageId`. A missing `iconUrl` becomes an empty string. Values are trimmed. Never throws:
   * blank input, malformed JSON and a root that is not an array give an empty list.
   *
   * @param hostPackageId application ID of the running app, with or without the `.debug` suffix.
   */
  fun parse(json: String, hostPackageId: String): List<PromotedApp> {
    val array = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
    val hostId = hostPackageId.removeSuffix(DEBUG_SUFFIX)
    val hostIds = setOf(hostId, hostId + DEBUG_SUFFIX)
    return (0 until array.length())
      .mapNotNull { array.optJSONObject(it)?.toPromotedApp() }
      .filterNot { it.packageId in hostIds }
      .distinctBy { it.packageId }
  }

  private fun JSONObject.toPromotedApp(): PromotedApp? {
    val packageId = string("packageId")
    val title = string("title")
    if (packageId.isEmpty() || title.isEmpty()) return null
    return PromotedApp(packageId, title, string("iconUrl"))
  }

  /** `optString` is not used because Android's version turns a JSON `null` into the text "null". */
  private fun JSONObject.string(key: String) = (opt(key) as? String)?.trim().orEmpty()
}
