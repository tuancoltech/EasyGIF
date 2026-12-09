# Architecture Design — Explore More Apps (+ Firebase foundation)

> Spec: `spec.md` | API: `api.md` | Tasks: `tasks.md`
> Status: Approved (2026-12-06)

---

## 1. Component Map

```
 AboutActivity (XML, dialog theme)
   │  tap llcExplore
   ├──(1)──► Analytics.track(ExploreAppsOpened) ──► FirebaseAnalyticsTracker ──► Firebase Analytics
   │
   └──(2)──► ExploreAppsSheet : BottomSheetDialogFragment
                │  ComposeView { EasyGifTheme { ExploreAppsScreen(state, onAppClick) } }
                │
                ├── ExploreAppsViewModel ── StateFlow<ExploreAppsUiState>
                │        │
                │        └──► PromotedAppsRepository (interface)
                │                 │
                │                 └─ RemoteConfigPromotedAppsRepository
                │                       ├─ RemoteConfigGateway (interface) ◄── FirebaseRemoteConfigGateway ──► Firebase Remote Config
                │                       └─ PromotedAppsParser (pure)
                │
                └── tile tap ──► dismiss() ──► Context.openPlayStoreListing(packageId)

 MyApplication.onCreate / EulaActivity.onAgree
   └──► FirebaseConsent.apply(accepted) ──► Analytics + Crashlytics collection on/off
```

Layering follows the existing GIF Split pattern: Activity/Fragment renders state and forwards events, a `ViewModel` owns state, a repository owns data access. There is no DI framework in Easy GIF, so dependencies are passed through a `ViewModelProvider.Factory` (as in `GifSplitViewModel.factory(...)`) and a single lazy `Analytics` instance on `MyApplication`.

---

## 2. New Components

All feature code lives in two new packages: `com.nht.gif.explore` and `com.nht.gif.analytics`. This is deliberate (the rest of the app is flat) so the feature stays removable as one unit.

### 2.1 `com.nht.gif.explore`

| Class | Kind | Responsibility |
|-------|------|----------------|
| `PromotedApp` | data class | `packageId`, `title`, `iconUrl` (empty when absent). |
| `PromotedAppsParser` | `object` (pure) | `parse(json, hostPackageId): List<PromotedApp>`. Skips invalid entries, removes the host app (with or without `.debug`), de-duplicates by `packageId`, never throws. |
| `RemoteConfigGateway` | interface | The only seam to Firebase Remote Config: `suspend fun fetchAndActivate(): Boolean`, `fun activatedJson(): String`, `fun defaultJson(): String`. Exists so repository logic is JVM-testable with a fake. |
| `FirebaseRemoteConfigGateway` | class | Implements the gateway over `FirebaseRemoteConfig`. Registers `R.xml.remote_config_defaults`; `defaultJson()` reads the same XML resource. A thin adapter: `fetchAndActivate()` is not unit-tested; `defaultJson()` is checked on a device by `FirebaseRemoteConfigGatewayTest`. |
| `PromotedAppsRepository` | interface | `suspend fun getPromotedApps(): List<PromotedApp>`. |
| `RemoteConfigPromotedAppsRepository` | class | Implements the fallback chain (§4). Takes the gateway, host package id, timeout (default 5 s) and an `IO` dispatcher. |
| `ExploreAppsUiState` | sealed interface | `Loading`, `Empty`, `Apps(list)`. |
| `ExploreAppsViewModel` | `ViewModel` | Loads once on creation, exposes `StateFlow<ExploreAppsUiState>`. Has a `factory(...)` like `GifSplitViewModel`. |
| `ExploreAppsSheet` | `BottomSheetDialogFragment` | Hosts the `ComposeView`, forces `STATE_EXPANDED`, handles the tile click (dismiss, then open Google Play). |
| `ExploreAppsScreen` | `@Composable` | Stateless. Title + `LazyVerticalGrid` (3 columns) or loading / empty content. |
| `PromotedAppTile` | `@Composable` (private) | Icon via `AndroidView` + Glide, 2-line label, merged semantics. |
| `openPlayStoreListing` | extension on `Context` | `market://` first, `https://play.google.com` fallback, failures swallowed. |

### 2.2 `com.nht.gif.analytics`

| Class | Kind | Responsibility |
|-------|------|----------------|
| `Analytics` | interface | `fun track(event: AnalyticsEvent)`. Call sites never see Firebase types. |
| `AnalyticsEvent` | sealed interface | Each event owns its wire `name` and string `params`. First member: `ExploreAppsOpened` (`explore_apps_opened`, no params). |
| `FirebaseAnalyticsTracker` | class | `Analytics` over `FirebaseAnalytics.logEvent`. |
| `FirebaseConsent` | `object` | `apply(context, accepted: Boolean)` sets Analytics and Crashlytics collection. Collection is only ever enabled when `accepted && !BuildConfig.DEBUG`. |

This mirrors StandBy's `Analytics` / `AnalyticsEvent` split, reduced to what Easy GIF needs today (no user properties, no numeric params).

---

## 3. Modified Components

| Component | Change |
|-----------|--------|
| `activity_about.xml` | New row `llcExplore` between `llcDonate` and the legal-links divider, copied from the Donate row structure (min height 64dp, padding 16dp, ripple, TitleMedium + BodyMedium grey), plus one divider. |
| `AboutActivity` | `binding.llcExplore.onClick { … }`: unless the sheet is already showing, `MyApplication.analytics.track(ExploreAppsOpened)` and `ExploreAppsSheet().show(supportFragmentManager, ExploreAppsSheet.TAG)`. |
| `values/themes.xml` | New `ThemeOverlay.EasyGif.BottomSheetDialog` and `Widget.EasyGif.BottomSheet`, used only by `ExploreAppsSheet`: they give the sheet container the app's `@color/light` background, which is white under the dialog-themed About screen. |
| `MyApplication` | Exposes `val analytics: Analytics by lazy { FirebaseAnalyticsTracker(...) }`; calls `FirebaseConsent.apply(this, MySettings.eulaAccepted)` in `onCreate()`. |
| `EulaActivity` | After `MySettings.eulaAccepted = true`, calls `FirebaseConsent.apply(this, true)` so collection starts in the same session. |
| `EulaScreen` (`ui/EulaScreen.kt`) | Two new `Text` blocks after `privacy_policy_line_1`, rendering `privacy_policy_line_2` and `privacy_policy_line_3` with the same style and spacing as the existing privacy line. |
| `MySettings` | `INT_EULA_VERSION_LATEST` bumped (forces re-acceptance by every existing user). |
| `AndroidManifest.xml` | `INTERNET` permission; `com.google.android.gms.permission.AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION` and `ACCESS_ADSERVICES_AD_ID` removed with `tools:node="remove"` (Q6); `firebase_analytics_collection_enabled=false`, `firebase_crashlytics_collection_enabled=false` and `google_analytics_adid_collection_enabled=false` meta-data. |
| `values/` + `values-zh/strings.xml` | New strings (spec §8); rewritten `privacy_policy_line_1` and `eula_line_addition`; new `privacy_policy_line_2` and `privacy_policy_line_3` (wording in spec §8.1). |
| `res/xml/remote_config_defaults.xml` | New: bundled default for `promoted_apps`. |
| `app/build.gradle`, `build.gradle`, `libs.versions.toml` | Google Services + Crashlytics plugins, Firebase BoM, `firebase-config`, `firebase-analytics`, `firebase-crashlytics`; `org.json:json` as `testImplementation`. |
| `proguard-rules.pro` | Only if the release build shows missing rules (none expected; Firebase and Glide ship consumer rules). |

`BaseActivity` is not changed. Its debug-only `setDefaultUncaughtExceptionHandler` replaces any previous handler in debug builds, where Crashlytics collection is disabled anyway; release builds never install it.

---

## 4. Data Flow and Fallback Chain

```
ExploreAppsViewModel.init
   state = Loading
   repository.getPromotedApps()                       [IO dispatcher]
      │
      ├─ withTimeoutOrNull(5 s) { gateway.fetchAndActivate() }   result ignored; failure/timeout is not an error
      │
      ├─ apps = parse(gateway.activatedJson())          ← fresh value, or last activated, or RC default (RC resolves this)
      ├─ if apps.isEmpty(): apps = parse(gateway.defaultJson())   ← handles an activated value that is blank or invalid
      └─ return apps
   state = if (apps.isEmpty()) Empty else Apps(apps)
```

Why this shape:
- `FirebaseRemoteConfig.getString(key)` already returns the last activated value when a fetch fails, and the registered XML default when nothing was ever activated. The repository therefore never needs its own cache.
- StandBy wraps `fetchAndActivate()` and the parse in one `runCatching`, so a failed fetch shows "empty" even with a cached list. Here the fetch is isolated and the parse always runs.
- Remote Config's 12-hour minimum fetch interval means most opens return immediately from the cache; the 5-second bound only matters on the first open of a fetch window on a bad network.
- The extra `defaultJson()` read costs a few lines and covers the one case Remote Config cannot (an activated value that exists but is unusable, e.g. a typo in the console). If you prefer the simpler variant, drop that line and `defaultJson()`; AC-T3 would then be reworded.

---

## 5. Threading Model

| Operation | Thread | Rationale |
|-----------|--------|-----------|
| `fetchAndActivate()` | `Dispatchers.IO` (suspends on the Play-services `Task`) | Network. |
| JSON parse, XML default read | `Dispatchers.IO` | Keeps the main thread free (AC-D6). |
| ViewModel state updates | `viewModelScope` (Main) | `StateFlow` is collected by Compose. |
| Glide image requests | Glide's own executors | Standard Glide behavior. |
| `Analytics.track` | Any | `FirebaseAnalytics.logEvent` is thread-safe and asynchronous. |

The Play-services `Task` is awaited with the same `suspendCancellableCoroutine` shape StandBy uses; no extra coroutines-play-services dependency.

---

## 6. UI Composition

- `ExploreAppsSheet.onCreateView` returns a `ComposeView` with `ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed`, content wrapped in the existing `EasyGifTheme`.
- Sheet background is set to `@color/light` and the drag handle uses `BottomSheetDragHandleView` tinted `@color/green_light` (as in `bottom_sheet_video_to_gif_crop_ratio.xml`). Compose content therefore only draws the title and grid.
- `ExploreAppsScreen` follows StandBy's structure (title, then `when (state)`), restyled to the spec: 24dp side margins, `titleMedium` in `green_dark`, 48dp bottom padding.
- Tile icon: `AndroidView { ImageView }` with `clipToOutline` and a 12dp rounded outline; Glide `load(url).placeholder(R.drawable.ic_apps_24).error(R.drawable.ic_apps_24)`; the request is cleared in the `onRelease` callback. The `ImageView` is `importantForAccessibility = no`; the tile (`Modifier.clickable(onClickLabel = …, role = Role.Button)` with merged descendants) carries the label. This is the same interop pattern as `FileSavedScreen` (open question Q1 in the spec).
- The tile's click handler runs in the fragment: capture the host `Activity` first, call `dismiss()`, then `activity.openPlayStoreListing(packageId)` with `FLAG_ACTIVITY_NO_HISTORY or FLAG_ACTIVITY_MULTIPLE_TASK` (same flags as StandBy). Using the Activity context avoids needing `FLAG_ACTIVITY_NEW_TASK`.
- A new drawable `ic_apps_24` (Material "apps" grid icon, `pathData` from StandBy) is added to `res/drawable`.

---

## 7. Firebase Setup

| Area | Design |
|------|--------|
| Gradle | `libs.versions.toml` gets: `firebase-bom` (35.2.0), `firebase-config`, `firebase-analytics`, `firebase-crashlytics`, plugins `google-services` (4.6.0) and `firebase-crashlytics` (3.0.8). Root `build.gradle` declares both plugins `apply false`; `app/build.gradle` applies them. These are newer than StandBy's versions and Easy GIF is on AGP 9.0.1, so the first build verifies the combination (task FB-5). |
| Config file | `app/google-services.json` is read from the working tree. Committing it is decided in spec Q5 (default: not committed; `.gitignore` entry and a short "how to get the file" note in `README.md`). |
| Crashlytics mapping | The Crashlytics plugin uploads the R8 mapping for `release`. Both `minifyEnabled true` and `shrinkResources true` remain. Debug builds disable mapping upload and collection. `composeCompiler.includeComposeMappingFile` is `false`: with the Compose group-key block in `mapping.txt`, Crashlytics left every frame obfuscated. |
| Remote Config settings | Fetch timeout 5 s (matches the repository bound). Minimum fetch interval: SDK default (12 h) in release, 0 in debug so list edits are testable. |
| Collection gate | Manifest meta-data disables Analytics and Crashlytics at startup; `FirebaseConsent.apply` enables them only when the current EULA is accepted and the build is not debug. Remote Config still creates an installation ID, but it is only touched from About, which requires an accepted EULA. |

---

## 8. Testing Strategy (TDD for core logic, per AGENTS.md)

| Test class | Scope | Key cases |
|------------|-------|-----------|
| `PromotedAppsParserTest` (JVM) | Pure parsing | blank / `null`-ish input; malformed JSON; entry missing id or title; missing `iconUrl`; host package and `.debug` host removed; duplicates keep first; order preserved. Needs `org.json:json` on the unit-test classpath because the Android stubs return defaults. |
| `RemoteConfigPromotedAppsRepositoryTest` (JVM, fake gateway, `runTest`) | Fallback chain | fetch succeeds → fresh list; fetch throws → activated list still returned; fetch exceeds 5 s (virtual time) → activated list returned; activated invalid → default list; both invalid → empty; exceptions never escape. |
| `RemoteConfigDefaultsXmlTest` (JVM) | Bundled default list | The XML in the source tree holds 8 valid entries that the parser keeps; 7 remain once the host is removed; `&amp;` is decoded to `&`; every icon is an `https` address. |
| `FirebaseRemoteConfigGatewayTest` (instrumented, no network) | Reading the XML on Android | `defaultJson()` parses to 7 apps without the host and keeps plain `&` in titles. |
| `ExploreAppsViewModelTest` (JVM, fake repository) | State | starts `Loading`; non-empty → `Apps`; empty → `Empty`; loads once, not per collector. |
| `PlayStoreLinksTest` (JVM) | Play listing addresses | the `market://` address opens the Play Store app; the `https` address opens the Play Store site; characters that could change the address are encoded. |
| `AnalyticsEventTest` (JVM) | Wire names | `ExploreAppsOpened.name == "explore_apps_opened"`, params empty. |
| `ExploreAppsScreenTest` (instrumented, emulator) | Screen on a device | each state renders; one tap reports one app; merged semantics and click label. |
| UI (row, sheet, tiles, intents) | Manual on device | Exempt from TDD per AGENTS.md; checked against the approved preview. |

Existing tests must keep passing (AC-F6).

---

## 9. Risks and Mitigations

| Risk | Mitigation |
|------|-----------|
| Existing users were told "no internet, no data collection" and accepted that. | EULA version bump forces re-acceptance; policy text rewritten (AC-P1, AC-P3); collection stays off until accepted (AC-F4). |
| `BottomSheetDialogFragment` opened from the dialog-themed `AboutActivity` may pick up unexpected styling. | Verified on device in task UI-5: the container was white. `ExploreAppsSheet` sets its own theme overlay (`getTheme()`), so `Theme.EasyGif.Dialog` stays unchanged. |
| Crashlytics plugin + AGP 9.0.1 + R8 resource shrinking is an untested combination here. | Dedicated build-verification task (FB-5) before any feature code depends on it. |
| `AndroidView` per tile is heavier than a native Compose image. | Lists are small (single digits); revisit with `glide-compose` if the list grows (Q1). |
| A bad Remote Config value hides all promotion. | Parser never throws; invalid activated value falls back to the bundled default. |
| First open on a slow network shows a spinner for up to 5 s. | Accepted; cached value is used afterward, so only the first fetch window pays this. |
| Release APK grows with Firebase. | Measure before/after in FB-5 and record it. |
| GPL-3.0 project linking proprietary SDKs. | Tracked as spec Q4; decision needed before release. |
| Play "bitmap optimization" insight may stop being a false positive. | Re-check the insight after release; the earlier rationale (no network code) no longer holds. |
