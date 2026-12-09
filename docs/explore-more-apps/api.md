# API Documentation — Explore More Apps (+ Firebase foundation)

> Spec: `spec.md` | Architecture: `architecture.md` | Tasks: `tasks.md`
> Status: Approved (2026-12-06)

Signatures below are the contract the implementation and tests are written against. Everything is Kotlin. Non-private declarations get KDoc in the code, per the project rules.

---

## 1. `com.nht.gif.analytics`

### `interface Analytics`

SDK-agnostic sink for product analytics events.

```kotlin
interface Analytics {
    fun track(event: AnalyticsEvent)
}
```

| Member | Contract |
|--------|----------|
| `track(event)` | Records one occurrence of [event]. Thread-safe, non-blocking, never throws. A no-op while collection is disabled (see `FirebaseConsent`). |

Access: `MyApplication.analytics` (lazy `FirebaseAnalyticsTracker`). Tests pass a fake `Analytics`.

---

### `sealed interface AnalyticsEvent`

```kotlin
sealed interface AnalyticsEvent {
    val name: String
    val params: Map<String, String>

    data object ExploreAppsOpened : AnalyticsEvent {
        override val name = "explore_apps_opened"
        override val params = emptyMap<String, String>()
    }
}
```

| Event | `name` | `params` | Logged by |
|-------|--------|----------|-----------|
| `ExploreAppsOpened` | `explore_apps_opened` | none | `AboutActivity`, on tap of `llcExplore` |

Event names must be ≤ 40 characters and use `snake_case` (GA4 limit).

---

### `class FirebaseAnalyticsTracker(context: Context) : Analytics`

Implements [Analytics] with `FirebaseAnalytics.logEvent(name, bundle)`, where the `Bundle` holds `params` as string extras. The only class outside `FirebaseConsent` that references `FirebaseAnalytics`.

---

### `object FirebaseConsent`

```kotlin
object FirebaseConsent {
    fun apply(context: Context, eulaAccepted: Boolean)
}
```

Turns Firebase Analytics and Crashlytics collection on or off.

| Input | Result |
|-------|--------|
| `eulaAccepted == true` and release build | `setAnalyticsCollectionEnabled(true)`, `setCrashlyticsCollectionEnabled(true)` |
| `eulaAccepted == false` | both `false` |
| debug build (`BuildConfig.DEBUG`) | both `false` regardless of `eulaAccepted` |

- Idempotent; safe to call on every process start.
- Called from `MyApplication.onCreate()` with `MySettings.eulaAccepted`, and from `EulaActivity` right after the user accepts.
- Manifest meta-data keeps both disabled until this runs.

---

## 2. `com.nht.gif.explore`

### `data class PromotedApp`

```kotlin
data class PromotedApp(
    val packageId: String,   // Google Play application ID, never blank
    val title: String,       // display name, never blank
    val iconUrl: String,     // HTTPS URL, or "" when the entry has none
)
```

---

### `object PromotedAppsParser`

```kotlin
fun parse(json: String, hostPackageId: String): List<PromotedApp>
```

Pure function; no Android framework state beyond `org.json`.

| Rule | Behavior |
|------|----------|
| Blank `json` | `emptyList()` |
| Not valid JSON, or root is not an array | `emptyList()` (never throws) |
| Element is not an object | skipped |
| `packageId` or `title` missing/blank | element skipped |
| A field that is not a JSON string (including `null`) | counts as missing |
| `iconUrl` missing | kept, `iconUrl = ""` |
| Host app | `hostPackageId` with any `.debug` suffix removed is the base id; an element equal to the base id or to `<base>.debug` is dropped |
| Duplicate `packageId` | first occurrence kept |
| Order | array order preserved |

Values are trimmed of surrounding whitespace.

---

### `interface RemoteConfigGateway`

```kotlin
interface RemoteConfigGateway {
    suspend fun fetchAndActivate(): Boolean
    fun activatedJson(): String
    fun defaultJson(): String

    companion object {
        const val KEY_PROMOTED_APPS = "promoted_apps"
    }
}
```

| Member | Contract |
|--------|----------|
| `fetchAndActivate()` | Fetches from the backend (honoring the minimum fetch interval) and activates the result. Returns `true` if new values were activated. **May throw** on network/Firebase errors; callers must catch (and must rethrow `CancellationException`). Suspends; the caller applies the timeout. |
| `activatedJson()` | Value of `promoted_apps` as Remote Config resolves it: last activated remote value, otherwise the registered default, otherwise `""`. Non-suspending, never throws. |
| `defaultJson()` | Value of `promoted_apps` from the bundled `remote_config_defaults.xml`, or `""` if absent. Never throws. |

Implementation: `FirebaseRemoteConfigGateway(context: Context)`. On creation it applies settings (fetch timeout 5 s; minimum fetch interval 0 in debug, SDK default otherwise) and registers `R.xml.remote_config_defaults`.

---

### `interface PromotedAppsRepository`

```kotlin
interface PromotedAppsRepository {
    suspend fun getPromotedApps(): List<PromotedApp>
}
```

**Returns** the apps to show, possibly empty. **Never throws** (other than `CancellationException`). Main-safe: switches to the IO dispatcher internally.

### `class RemoteConfigPromotedAppsRepository`

```kotlin
class RemoteConfigPromotedAppsRepository(
    private val gateway: RemoteConfigGateway,
    private val hostPackageId: String,
    private val fetchTimeoutMs: Long = 5_000,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : PromotedAppsRepository
```

Algorithm (spec AC-D3, AC-T4):

1. `withTimeoutOrNull(fetchTimeoutMs) { gateway.fetchAndActivate() }`, with every exception except `CancellationException` caught — failure and timeout are ignored. Cancellation is rethrown, so a cancelled caller is not mistaken for a failed fetch.
2. `apps = parse(gateway.activatedJson(), hostPackageId)`.
3. If `apps` is empty: `apps = parse(gateway.defaultJson(), hostPackageId)`.
4. Return `apps`.

The Remote Config key is `RemoteConfigGateway.KEY_PROMOTED_APPS` (`"promoted_apps"`); only gateway implementations use it.

---

### `sealed interface ExploreAppsUiState`

```kotlin
sealed interface ExploreAppsUiState {
    data object Loading : ExploreAppsUiState
    data object Empty : ExploreAppsUiState
    data class Apps(val apps: List<PromotedApp>) : ExploreAppsUiState
}
```

`Apps.apps` is never empty; an empty result is always `Empty`.

---

### `class ExploreAppsViewModel`

```kotlin
class ExploreAppsViewModel(
    private val repository: PromotedAppsRepository,
) : ViewModel() {
    val uiState: StateFlow<ExploreAppsUiState>

    companion object {
        fun factory(repository: PromotedAppsRepository): ViewModelProvider.Factory
    }
}
```

- Initial value `Loading`; one load is started in `init` and finishes with `Apps` or `Empty`.
- Survives configuration changes; no refetch on rotation.
- `uiState` is read-only (`asStateFlow()`).

---

### `class ExploreAppsSheet : BottomSheetDialogFragment`

```kotlin
class ExploreAppsSheet : BottomSheetDialogFragment() {
    companion object { const val TAG = "ExploreAppsSheet" }
}
```

- Shown with `ExploreAppsSheet().show(supportFragmentManager, ExploreAppsSheet.TAG)`.
- Creates its own `RemoteConfigPromotedAppsRepository(FirebaseRemoteConfigGateway(...), BuildConfig.APPLICATION_ID)` and obtains the ViewModel through `ExploreAppsViewModel.factory(...)`.
- Behavior set to `STATE_EXPANDED` and `skipCollapsed`, same as `BottomSheetVideoToGifCropRatio`.
- On tile tap: captures `requireActivity()`, calls `dismiss()`, then `activity.openPlayStoreListing(packageId)`.

---

### `@Composable fun ExploreAppsScreen`

```kotlin
@Composable
fun ExploreAppsScreen(
    state: ExploreAppsUiState,
    onAppClick: (PromotedApp) -> Unit,
    modifier: Modifier = Modifier,
)
```

Stateless; renders the title and the content for `state` (spinner / message / 3-column grid). Reports a tap through `onAppClick` exactly once per tap. Must be wrapped in `EasyGifTheme`. Has an `@Preview` for each state.

---

### `fun Context.openPlayStoreListing(packageId: String)`

Opens the Google Play listing for `packageId`.

1. `startActivity(ACTION_VIEW, market://details?id=<packageId>)` with `FLAG_ACTIVITY_NO_HISTORY or FLAG_ACTIVITY_MULTIPLE_TASK`.
2. On any failure: `startActivity(ACTION_VIEW, https://play.google.com/store/apps/details?id=<packageId>)`.
3. If that also fails: do nothing.

The two addresses come from `internal fun playStoreMarketUrl(packageId)` and `playStoreWebUrl(packageId)`, which URL-encode `packageId` because it comes from a remotely edited list.

Must be called with an Activity context (no `FLAG_ACTIVITY_NEW_TASK` is added). Never throws. Main thread.

---

## 3. Remote Config Contract

| Item | Value |
|------|-------|
| Key | `promoted_apps` |
| Type | String (JSON array), see `spec.md` §6 |
| Bundled default file | `app/src/main/res/xml/remote_config_defaults.xml` |
| Default content (spec Q2, resolved) | The 8-entry list below. The host app's own entry (`com.nht.gif`) is removed by the parser, so 7 tiles are shown. |

```xml
<?xml version="1.0" encoding="utf-8"?>
<defaultsMap>
  <entry>
    <key>promoted_apps</key>
    <value>[
      {
        "packageId": "com.easysoft.standby",
        "title": "StandBy: Clock &amp; Screen Saver",
        "iconUrl": "https://play-lh.googleusercontent.com/Cxjb9imozz57t426WqmnaQuRgU8BzFHFKips839iODJzUHSSPMyoQGtcwWYQpkkqImFeT-OJ5GR8lE_aSnVdaw=w480-h960-rw"
      },
      {
        "packageId": "com.nht.gif",
        "title": "Easy GIF",
        "iconUrl": "https://play-lh.googleusercontent.com/lctevOSOsjqEsDNLw8v97LL4Dho_RlR7IdE8FQTse3of169xOrDvcwh1hrsxi9fEaXd65pOZgmPRE5htF8uWAyM=w480-h960-rw"
      },
      {
        "packageId": "com.easysoft.tracklog.photo",
        "title": "TrackPix: Running Photo Editor",
        "iconUrl": "https://play-lh.googleusercontent.com/B6RcIyCZUUGprR1tkK-za85g7beByDo67mD7N5IrceE4gczZnDIgBpsL5rrpADQB5JChx6dFf9zAoPPDZWZQ43o=w480-h960-rw"
      },
      {
        "packageId": "com.easysoft.bookvoice",
        "title": "Ru — Voice Book",
        "iconUrl": "https://play-lh.googleusercontent.com/c2C5qj1GFV0c3CUeu5WM_37LE_Rho47b_MzGOSQdjPFos1q7OTTuM9NpUkxwwv3NW2I-cXgkzFCw8UuWd9JOFA=w480-h960-rw"
      },
      {
        "packageId": "com.easysoft.lunar.almanac",
        "title": "Lunar Almanac: Lịch Vạn Niên",
        "iconUrl": "https://play-lh.googleusercontent.com/xyv68zjFVBTDPlY5jgVlq-cRjPwRo1u0kKP5-cY51A4E0K-sZnxz35RWDd9sH4GgafI-DamTBSgYfds6qiywPA=w480-h960-rw"
      },
      {
        "packageId": "com.easysoft.sudoku",
        "title": "Sudoku: Brain Training Puzzle",
        "iconUrl": "https://play-lh.googleusercontent.com/cY4BUlODLgUJ9dNYX04dSGCHBch-NOpcHIrn_2VIx9KD1BjoeTdghocL687_F9wgC9ukPqXVKSS1NfSVN4uSNA=w480-h960-rw"
      },
      {
        "packageId": "com.easysoft.gomo.tungkinh",
        "title": "Gõ Mõ Tụng Kinh",
        "iconUrl": "https://play-lh.googleusercontent.com/U2jrp8MQa4zMmVKST02ec__tUudLMDGDKyw_ULj-wY6xuFOUjp_xY4DWuDPIqKC1uJZ1NOvqMeSuXN6f4WqWJA=w480-h960-rw"
      },
      {
        "packageId": "com.easysoft.tinh",
        "title": "Tinh: Meditation &amp; Mindfulness",
        "iconUrl": "https://play-lh.googleusercontent.com/KxMERKCDcQ2KGUkJ_nSw8UhqzPpqVOx-bxa30xY5m8zv-ndMWrd4u4bW0zE2iPAUpZ-POhSYC8vErcDpCi2QZg=w480-h960-rw"
      }
    ]</value>
  </entry>
</defaultsMap>
```

**XML escaping:** inside this file every `&` must be written `&amp;` (as in the StandBy and Tinh titles above). The XML parser decodes it, so `defaultJson()` returns the plain `&`. The value pasted into the Firebase console is raw JSON and is **not** escaped.

Icon URLs are 480 px Play CDN images; Glide downsizes them to the 56dp tile and keeps them in its disk cache, so icons seen once still render offline.

To change the list: edit the `promoted_apps` parameter in the Firebase console and publish. Devices pick it up on the next fetch window (up to 12 h in release).

---

## 4. Manifest and Build Entries

### `AndroidManifest.xml`

```xml
<uses-permission android:name="android.permission.INTERNET" />

<!-- Easy GIF is ad-free: drop the advertising permissions that the Firebase Analytics SDK merges in (spec Q6). -->
<uses-permission
    android:name="com.google.android.gms.permission.AD_ID"
    tools:node="remove" />
<uses-permission
    android:name="android.permission.ACCESS_ADSERVICES_ATTRIBUTION"
    tools:node="remove" />
<uses-permission
    android:name="android.permission.ACCESS_ADSERVICES_AD_ID"
    tools:node="remove" />

<meta-data android:name="firebase_analytics_collection_enabled" android:value="false" />
<meta-data android:name="firebase_crashlytics_collection_enabled" android:value="false" />
<meta-data android:name="google_analytics_adid_collection_enabled" android:value="false" />
```

### `gradle/libs.versions.toml` (names; versions fixed at implementation time)

| Alias | Kind |
|-------|------|
| `firebase-bom` | platform BoM |
| `firebase-config`, `firebase-analytics`, `firebase-crashlytics` | libraries |
| `google-services` (4.6.0), `firebase-crashlytics` (3.0.8) | plugins |
| `org-json` | `testImplementation` library (`org.json:json`) |

---

## 5. String Resources and Constants

Strings: see `spec.md` §8 (`values/` and `values-zh/`).

| Resource / constant | Value | Purpose |
|---------------------|-------|---------|
| `R.drawable.ic_apps_24` | Material "apps" vector | Icon placeholder / error image |
| `R.xml.remote_config_defaults` | see §3 | Bundled default list |
| `MySettings.INT_EULA_VERSION_LATEST` | new value, greater than `202400000` | Forces re-acceptance of the updated agreement |
