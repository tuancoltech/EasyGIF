# Tasks — Explore More Apps (+ Firebase foundation)

> Spec: `spec.md` | Architecture: `architecture.md` | API: `api.md`
> Feature branch: implement from `main`
> Order: Documentation → Epic A (Firebase) → Epic B (Privacy) → Epic C (Data) → Epic D (UI) → Epic E (Release). Epic A is the prerequisite for the analytics event and for Remote Config; B must land before anything ships; C and D can overlap once A is verified (FB-5).
> TDD (AGENTS.md): for every "tests first" item, write the failing tests, then the implementation, then run them.

---

## Blocking decisions

- [x] **Q1 / Q2 / Q3 / Q5** — Resolved 2026-12-06 (`spec.md` §11): `AndroidView` + Glide; default list in `api.md` §3; no click event; `google-services.json` stays out of git.
- [ ] **Q4** — Decided 2026-12-06: keep Firebase. Still to do: resolve the license question (legal advice and/or the other contributors' consent to a GPLv3 §7 linking exception) before REL-1. If it cannot be resolved, fall back to dropping Firebase (docs rewrite). The developer chose on 2026-12-09 to continue the integration and set this question aside for now; it stays open and listed in `data-safety.md`.
- [x] **Q6** — Decided 2026-12-06: remove the advertising-ID permission (PRIV-5). Extended 2026-12-09 to the two `ACCESS_ADSERVICES_*` permissions.
- [x] **PRIV-2 wording** — Approved 2026-12-06 (`spec.md` §8.1).
- [x] **`google-services.json`** — Supplied 2026-12-07. One file at `app/google-services.json` serves both variants; builds and unit tests fail without it. Files under `app/src/<variant>/` would override it, so keep none there.

---

## Documentation

- [x] **DOC-1** — `spec.md`
- [x] **DOC-2** — `architecture.md`
- [x] **DOC-3** — `api.md`
- [x] **DOC-4** — `tasks.md` (this file)
- [x] **DOC-5** — Flip the "Status" line of all four docs from "Draft" to "Approved" once you sign off on the set. (Approved 2026-12-06; `tasks.md` has no Status line.)

---

## Epic A — Firebase foundation (prerequisite story)

> Goal: Analytics, Crashlytics and Remote Config are wired up, disabled by default, and the release build is proven healthy before any feature code depends on them. Covers AC-F1 … AC-F6.

- [x] **FB-1** — Create the Firebase project/apps for `com.nht.gif` and `com.nht.gif.debug`; place `google-services.json` at `app/google-services.json`. *(Manual, developer, console access needed; I will ask for the file before FB-4.)*
- [x] **FB-2** — Add `app/google-services.json` to `.gitignore` (Q5: kept out of git) and add a short "Firebase setup" note to `README.md` explaining how contributors obtain the file.
- [x] **FB-3** — Add to `gradle/libs.versions.toml`: `firebase-bom`, `firebase-config`, `firebase-analytics`, `firebase-crashlytics`, plugins `google-services` and `firebase-crashlytics`, and the `org-json` test library.
- [x] **FB-4** — Apply the plugins in root `build.gradle` (`apply false`) and `app/build.gradle`; add the dependencies; add the two manifest meta-data entries that disable Analytics and Crashlytics collection at startup.
- [x] **FB-5** — Build verification on AGP 9.0.1 / Gradle 9.1.0: `assembleDebug`, `assembleRelease` (R8 + resource shrinking), existing unit tests. Confirm the Crashlytics mapping upload runs for release only. Record release APK size before vs. after Firebase. (2026-12-07: 25,044,620 → 26,804,064 bytes with FB-6/FB-7 code, +1.76 MB.)
- [x] **FB-6** — *(tests first)* `AnalyticsEventTest`; then `Analytics`, `AnalyticsEvent` (`ExploreAppsOpened`), `FirebaseAnalyticsTracker`; add `MyApplication.analytics`.
- [x] **FB-7** — `FirebaseConsent.apply(...)`; call it from `MyApplication.onCreate()` and from `EulaActivity` after `MySettings.eulaAccepted = true`. Collection stays off in debug builds.
- [x] **FB-8** — Verify on a release-like build with the EULA accepted: a deliberate test crash appears in Crashlytics with a deobfuscated stack trace, and `explore_apps_opened` is visible (Analytics DebugView). Remove the test crash afterwards. Verify nothing is sent before the EULA is accepted. The Explore row does not exist until UI-5, so log the event and throw the crash from a temporary trigger that is never committed. (2026-12-09, Pixel 3a, minified test build under `com.nht.gif.debug`. Crashes stayed obfuscated until the Compose block was removed from `mapping.txt` with `includeComposeMappingFile = false`.)

---

## Epic B — Privacy and consent

> Covers AC-P1 … AC-P4.

- [x] **PRIV-1** — Add `<uses-permission android:name="android.permission.INTERNET" />`. Confirm `usesCleartextTraffic` is still `false`. (2026-12-09: confirmed in the merged release manifest.)
- [x] **PRIV-2** — Add the approved wording from `spec.md` §8.1 to `values/` and `values-zh/`: rewrite `eula_line_addition` and `privacy_policy_line_1`, add `privacy_policy_line_2` and `privacy_policy_line_3`, and render the two new keys with two new `Text` blocks in `EulaScreen`. Check the screen at 200% font scale in both languages (the text is longer than before). (2026-12-09: 200% font scale checked in en and zh on an API 34 emulator.)
- [x] **PRIV-3** — Bump `MySettings.INT_EULA_VERSION_LATEST`. Verify on a device with the previous build installed: the updated agreement is shown once, "Agree" continues to Main, "Disagree" closes the app. (2026-12-09, Pixel 3a, updating from 2026.5.2: the new agreement appeared, Exit closed the app, and after Agree it did not return.)
- [ ] **PRIV-4** — *(Release gate, non-code)* Complete every item in `data-safety.md`: the Data safety form, the advertising ID and ads declarations, and the store listing and privacy policy check.
- [ ] **PRIV-5** — *(Q6: decided)* Remove `com.google.android.gms.permission.AD_ID`, `android.permission.ACCESS_ADSERVICES_ATTRIBUTION` and `android.permission.ACCESS_ADSERVICES_AD_ID` with `tools:node="remove"` in the manifest, and answer "No" in Play Console's advertising ID declaration. Verify in the merged manifest that all three permissions are gone, and in Analytics DebugView that events still arrive. (Code verified 2026-12-09, Pixel 3a, release-style test build: no ad permissions in the APK, and `explore_apps_opened` uploaded (HTTP 204) with an empty advertising ID. Still open: the Play Console declaration.)

---

## Epic C — Data layer (all TDD)

> Covers AC-D1 … AC-D6, AC-T3, AC-T4.

- [x] **DATA-1** — *(tests first)* `PromotedAppsParserTest` (blank, malformed, non-array, missing id/title, missing icon, host and `.debug` host removed, duplicates, order, trimming); then `PromotedApp` and `PromotedAppsParser`.
- [x] **DATA-2** — *(tests first)* `RemoteConfigPromotedAppsRepositoryTest` with a fake `RemoteConfigGateway` and virtual time: fetch ok; fetch throws; fetch exceeds 5 s; activated invalid → default; both invalid → empty; `CancellationException` is not swallowed. Then `RemoteConfigGateway` and `RemoteConfigPromotedAppsRepository`.
- [x] **DATA-3** — `FirebaseRemoteConfigGateway` (settings, defaults registration, `defaultJson()` XML read) and `res/xml/remote_config_defaults.xml` containing the 8-entry list from `api.md` §3 (remember `&` is written `&amp;` in the XML). Verified (2026-12-09): `RemoteConfigDefaultsXmlTest` on the JVM, and `FirebaseRemoteConfigGatewayTest` on a Pixel 7 API 34 emulator, show that `defaultJson()` returns the plain `&` and parses to 7 apps after host filtering.
- [x] **DATA-4** — *(Manual)* Create the `promoted_apps` parameter in the Firebase console with the real list and publish it. (Published by the developer; confirmed 2026-12-09 on the Pixel 3a: the app fetched and activated the list of 8 apps, including "Learn Morse Code".)

---

## Epic D — Presentation

> Covers AC-E1 … AC-E4, AC-S1 … AC-S6, AC-T1 … AC-T2, AC-N1 … AC-N2, AC-X1 … AC-X4, AC-L1.

- [x] **UI-1** — *(tests first)* `ExploreAppsViewModelTest` with a fake repository (`Loading` → `Apps` / `Empty`, single load); then `ExploreAppsUiState`, `ExploreAppsViewModel` and its `factory(...)`.
- [x] **UI-2** — Add `ic_apps_24` and the five new strings in `values/` and `values-zh/` (spec §8).
- [x] **UI-3** — `ExploreAppsScreen` and the private tile composable (Glide via `AndroidView`, merged semantics, click label) with a `@Preview` per state.
- [x] **UI-3b** — *(Device check, emulator)* Add `ExploreAppsScreenTest`, a Compose UI test that runs on a device: each state renders (spinner, message, one tile per app); a tap on a tile reports that app exactly once; the tile's merged semantics and click label are what TalkBack reads. Needs `ui-test-junit4` and `ui-test-manifest` (see `libs.versions.toml` and `app/build.gradle`). (2026-12-09, Pixel 7 API 34 emulator: 6 tests pass.)
- [x] **UI-4** — `ExploreAppsSheet` (host, styling, `STATE_EXPANDED`) and `Context.openPlayStoreListing(...)`.
- [x] **UI-5** — Add `llcExplore` and its divider to `activity_about.xml`; wire `AboutActivity` (analytics event, then show the sheet). Check on device that the sheet is styled correctly when opened from the dialog-themed About screen; if not, set `bottomSheetDialogTheme` in `Theme.EasyGif.Dialog`. Compare against the approved preview. Then do a first pass of the whole flow on the emulator: About → row → sheet shows the list; a tap hands off to the Play listing (https fallback if the emulator has no Play Store); back and a scrim tap return to About. (2026-12-09, Pixel 7 API 34 emulator: row, sheet with 7 apps and icons, back and scrim dismissal, Play Store hand-off and browser fallback work. The sheet container was white under the dialog theme; fixed with a sheet-local `ThemeOverlay.EasyGif.BottomSheetDialog`, so `Theme.EasyGif.Dialog` is unchanged.)
- [x] **UI-6** — *(Device check, Pixel 3a; after DATA-4)* Manual QA matrix, including the live list from the Firebase console (a change published there appears after the next fetch; debug builds fetch every time): first install offline (bundled default shown), cached list then airplane mode (cached list shown), slow network (spinner ≤ 5 s), icon load failure, rotation, 200% font scale, TalkBack, predictive back, device without Play Store (https fallback). (2026-12-09, Pixel 3a, Android 12, debug build, live list. Passed: first install offline shows the 7-app bundled list with fallback icons; online fetch shows the 8-app live list with icons; offline again shows the cached list with cached icons; rotation keeps the sheet and list; 200% font keeps the sheet usable with names cut off after 2 lines; each tile is one focusable item carrying only the app name; a tile tap opens the Play listing. Covered elsewhere: no Play Store (browser fallback) and back or scrim dismissal on the API 34 emulator in UI-5; predictive back does not exist on Android 12; the 5-second limit by `RemoteConfigPromotedAppsRepositoryTest`. Not run: real TalkBack speech, and a slow network.)

---

## Epic E — Release readiness

> **Release gate:** do not publish until every item in `data-safety.md` is ticked.

- [ ] **REL-1** — Run the full unit-test suite, lint and the release build; all existing tests pass (AC-F6). Q4 must be resolved first.
- [x] **REL-1b** — *(Device check)* Install a release-style build on the Pixel 3a, with a `.debug` application ID suffix so that nothing is uploaded to the release Firebase app, as in Epic B. Open About → Explore more apps and check that the list, icons and Play hand-off work after R8 shrinking. (2026-12-09, Pixel 3a, Android 12: R8 and resource-shrunk release build with the `.debug` suffix, signed with the local debug key in a scratch copy of the repo so the real signing secrets were not used. Passed: with a clean install and the network on, the sheet shows the live 8-app list with icons; a tile tap opens the Play listing and two Backs return to About; with a clean install and the network off, the bundled 7-app default list shows; no crash. Not re-checked: the analytics upload, which Epic B verified.)
- [x] **REL-2** — Retrospectively update `README.md` (privacy statement, Firebase note) and any doc whose content drifted during implementation. (2026-12-09: `README.md` gained a Privacy section, the Explore feature, the Firebase row, the `explore/` and `analytics/` packages, version 2026.11.01 and target SDK 36; `architecture.md` gained the missing `PlayStoreLinksTest` row.)
- [ ] **REL-3** — Draft the Play "What's new" text (`create-release-notes`), mentioning the new row and the updated privacy policy.
- [ ] **REL-4** — After release: re-check the Play Console "bitmap image optimization" insight, since its earlier "no network code" rationale no longer applies, and update the project memory note accordingly.

---

## Done Criteria

All checkboxes above are ticked, all new unit tests pass, no existing tests are broken, the release build is verified on a device, and every item in `data-safety.md` is ticked.
