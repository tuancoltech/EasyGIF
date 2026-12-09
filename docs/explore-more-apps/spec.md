# Specification — Explore More Apps (+ Firebase foundation)

> Reference implementation: StandBy `explore/` package (`ExploreAppsScreen`, `ExploreAppsViewModel`, `PromotedAppsRepository`)
> Status: Approved (2026-12-06)
> Date: 2026-12-06

---

## 1. Overview

Cross-promote the developer's other apps from inside Easy GIF:

1. **Explore more apps** — a new row in the About dialog opens a bottom sheet with a 3-column grid of promoted apps. Tapping an app opens its Google Play listing.
2. **Firebase foundation** — Remote Config (supplies the app list), Analytics (measures uptake via the `explore_apps_opened` event) and Crashlytics. Easy GIF has no Firebase today, so this is a prerequisite epic for the feature.

The promoted list is controlled remotely, so it can change without an app release.

---

## 2. Decisions (approved)

| ID | Decision |
|----|----------|
| D1 | Entry point is a row in the About dialog, between **Donate** and the legal links. No change to Main, the toolbar or any other screen. |
| D2 | Data source is Firebase Remote Config (StandBy parity), key `promoted_apps`. |
| D3 | Offline/failed fetch falls back to the **last activated** Remote Config value, then to a **bundled default** list. The sheet shows the empty message only when both are empty or invalid. |
| D4 | Remote icons are loaded with **Glide** (already in the app). No Coil. |
| D5 | The sheet is a `BottomSheetDialogFragment` hosting a Compose grid, styled like `BottomSheetVideoToGifCropRatio`. |
| D6 | `explore_apps_opened` analytics event; Firebase Analytics and Crashlytics are integrated as prerequisite stories. |
| D7 | The app list is provided through Firebase Remote Config (no list is hard-coded other than the bundled default in D3). |

---

## 3. Scope

### In scope
- About-dialog row, bottom sheet, loading / apps / empty states, Play Store hand-off.
- Remote Config repository with fallback chain (cached → bundled default).
- Firebase integration: Google Services plugin, Remote Config, Analytics, Crashlytics.
- `Analytics` abstraction and the `explore_apps_opened` event.
- `INTERNET` permission.
- Privacy: in-app policy text (en + zh), EULA version bump, consent gate for Firebase collection.
- en + zh strings for everything new.

### Out of scope
- Promotion anywhere other than the About dialog (Main, toolbar, "File saved" screen).
- Retry button, pull-to-refresh, or search inside the sheet.
- Per-app click analytics (see §11, open question Q3).
- Fixing the existing low-contrast grey subtitle color app-wide.
- Replacing the debug-only crash dialog (`AppCrashedActivity`).

---

## 4. Acceptance Criteria

### 4.1 Entry point

| ID | Criterion |
|----|-----------|
| AC-E1 | The About dialog shows an "Explore more apps" row (subtitle "More apps from us") between **Donate** and the legal links, with a divider above and below. |
| AC-E2 | The row matches the sibling Donate rows: min height 64dp, horizontal padding 16dp, TitleMedium title, BodyMedium `@color/grey` subtitle, selectable ripple, no icon. |
| AC-E3 | Tapping the row opens the sheet and keeps the About dialog open underneath. Dismissing the sheet (back, scrim tap, drag) returns to About. |
| AC-E4 | Tapping the row logs `explore_apps_opened` (AC-A1) once per tap. |

### 4.2 Sheet

| ID | Criterion |
|----|-----------|
| AC-S1 | Container: `@color/light` background, 28dp top corners, drag handle tinted `@color/green_light`, expanded, max width 640dp on large screens. |
| AC-S2 | Title "More apps you might like": TitleMedium, `@color/green_dark`, 24dp side margins, min height 64dp. |
| AC-S3 | Grid: 3 fixed columns, 24dp side margins, 12dp column gap, 16dp row gap. |
| AC-S4 | Tile: 56dp icon with 12dp corner radius, 8dp gap, LabelMedium label (max 2 lines, ellipsis), 12dp vertical padding, whole tile clickable with a 12dp-rounded ripple. |
| AC-S5 | Bottom padding 48dp. If the list needs more height than the sheet allows (more than 9 apps on a phone), the grid scrolls inside the sheet. |
| AC-S6 | If an icon cannot load (no network, bad URL), the tile shows `ic_apps_24` and stays tappable. |

### 4.3 States

| ID | Criterion |
|----|-----------|
| AC-T1 | **Loading:** a 48dp circular indicator (`primary`) with 24dp padding is shown while the list is being resolved. |
| AC-T2 | **Apps:** the grid is shown when at least one valid app remains after parsing and self-filtering. |
| AC-T3 | **Empty:** "No apps to show right now. Check back later!" (BodyLarge, centered, 24dp padding) is shown only when the cached value **and** the bundled default both yield no valid apps. |
| AC-T4 | Loading never lasts longer than 5 seconds. After 5 seconds the repository stops waiting for the network and uses the cached value, then the bundled default (AC-D3). |

### 4.4 Data

| ID | Criterion |
|----|-----------|
| AC-D1 | The list comes from Remote Config key `promoted_apps` (JSON array, schema in §6). |
| AC-D2 | Entries with a blank `packageId` or blank `title` are skipped. A missing `iconUrl` is allowed (tile shows the fallback icon). Malformed JSON yields an empty list, never a crash. |
| AC-D3 | Fallback chain: (1) freshly fetched value, (2) last activated value from a previous session, (3) bundled default from `res/xml/remote_config_defaults.xml`. A failed or timed-out fetch must **not** hide an already cached list. |
| AC-D4 | The host app (`com.nht.gif`, with or without the `.debug` suffix) is never listed. |
| AC-D5 | Order is the order in the JSON array. Duplicate `packageId` entries keep the first. |
| AC-D6 | All network and parsing work runs off the main thread. |

### 4.5 Navigation to Google Play

| ID | Criterion |
|----|-----------|
| AC-N1 | Tapping a tile dismisses the sheet, then starts `ACTION_VIEW` for `market://details?id=<packageId>`. |
| AC-N2 | If that intent cannot be handled, `https://play.google.com/store/apps/details?id=<packageId>` is opened instead. If that also fails, nothing happens and the app does not crash. |

### 4.6 Analytics

| ID | Criterion |
|----|-----------|
| AC-A1 | `explore_apps_opened` (no params) is logged through an app-owned `Analytics` interface; call sites never reference Firebase types directly. |
| AC-A2 | Nothing is logged before the user has accepted the current EULA version (AC-P3). |

### 4.7 Firebase foundation

| ID | Criterion |
|----|-----------|
| AC-F1 | A Firebase app exists for `com.nht.gif` and `com.nht.gif.debug`; `google-services.json` is in `app/`. Whether the file is committed is decided in Q5. |
| AC-F2 | Dependencies and plugins are declared only in `gradle/libs.versions.toml` (Firebase BoM, `firebase-config`, `firebase-analytics`, `firebase-crashlytics`, Google Services plugin, Crashlytics plugin). |
| AC-F3 | Release builds upload the R8 mapping file so Crashlytics stack traces are readable. |
| AC-F4 | Analytics and Crashlytics collection are **disabled by default** (manifest meta-data) and enabled in code only after the current EULA is accepted. Debug builds keep collection disabled. |
| AC-F5 | The debug-only `AppCrashedActivity` handler keeps working and does not break release crash reporting. |
| AC-F6 | The release build still passes R8 and all existing unit tests. |

### 4.8 Privacy and consent

| ID | Criterion |
|----|-----------|
| AC-P1 | The in-app Privacy Policy (en + zh) and the EULA addition text no longer claim that the app does not connect to the Internet or collect information. They state what is collected: Firebase installation ID, anonymous usage events, and crash reports; and that promoted apps are fetched from the network. |
| AC-P2 | The app declares one new permission, `INTERNET`. The only other new permissions are the ones Firebase Analytics merges in: `ACCESS_NETWORK_STATE`, `WAKE_LOCK` and `BIND_GET_INSTALL_REFERRER_SERVICE`, none of which prompts the user. `usesCleartextTraffic` stays `false`. |
| AC-P3 | `INT_EULA_VERSION_LATEST` is bumped so every existing user sees the updated agreement once and must accept it. Declining keeps the current behavior (the app closes). |
| AC-P4 | The Google Play **Data safety** form is updated before release (Device or other IDs; App activity; Crash logs; Diagnostics; Approximate location). This is a release gate, not code: see `data-safety.md`. |

### 4.9 Localization and accessibility

| ID | Criterion |
|----|-----------|
| AC-L1 | Every new string exists in `values/strings.xml` and `values-zh/strings.xml` (§8). |
| AC-X1 | Row ≥ 64dp tall; tiles are ≥ 48dp in both dimensions (about 113 × 128dp on a 412dp phone). |
| AC-X2 | TalkBack reads the row as "Explore more apps, More apps from us". Each tile is one focus stop with role Button, announces the app title once (icon `contentDescription = null`), and has click label "Open in Google Play". |
| AC-X3 | Labels clamp to 2 lines at large font scales without clipping the icon; the sheet remains usable at 200% font scale. |
| AC-X4 | Predictive back dismisses the sheet first, then the About dialog. |

---

## 5. Platform Constraints

| Constraint | Detail |
|-----------|--------|
| `INTERNET` | Normal permission, granted at install. `market://` intents need no network permission. |
| Remote Config throttling | `fetchAndActivate()` respects the minimum fetch interval (default 12 hours). Most sheet opens are served from the cached activated value without a network round trip. |
| Firebase installation ID | Remote Config creates a Firebase installation ID even when Analytics is disabled, hence the privacy text and consent gate. The sheet is reachable only through About, which requires an accepted EULA (`BaseActivity`). |
| Play bitmap insight | The earlier "bitmap image optimization" insight was judged a false positive because the app had no network code. Glide's `HttpUrlFetcher` becomes real network use once `INTERNET` is added; that rationale no longer applies. |
| minSdk 29 / targetSdk 36 | No special handling needed for Firebase, Glide or Compose. |

---

## 6. Data Contract

Remote Config key `promoted_apps` — a JSON array:

```json
[
  { "packageId": "com.easysoft.standby", "title": "StandBy", "iconUrl": "https://example.com/icon.png" }
]
```

| Field | Required | Notes |
|-------|----------|-------|
| `packageId` | yes | Google Play application ID. |
| `title` | yes | Shown under the icon, max 2 lines. |
| `iconUrl` | no | HTTPS URL of a square icon, ideally 96 px or larger. Play CDN URLs ending in `=w480-h960-rw` are fine; Glide downsizes them to the 56dp view. |

Bundled default: `res/xml/remote_config_defaults.xml`, same key and schema, containing the full 8-entry list supplied for Q2 (StandBy, Easy GIF, TrackPix, Ru — Voice Book, Lunar Almanac, Sudoku, Gõ Mõ Tụng Kinh, Tinh). It is the same JSON as the console value, so a first install works offline. The host app's own entry (`com.nht.gif`) is kept in the list on purpose and removed at runtime (AC-D4), so 7 tiles (3 rows) are shown. Exact JSON: `api.md` §3.

---

## 7. Analytics Events

| Event | Params | Fired when |
|-------|--------|-----------|
| `explore_apps_opened` | none | The user taps the "Explore more apps" row. |

---

## 8. String Resources

| Key | `values` | `values-zh` |
|-----|----------|-------------|
| `explore_more_apps` | Explore more apps | 探索更多应用 |
| `explore_more_apps_summary` | More apps from us | 我们的更多应用 |
| `explore_apps_sheet_title` | More apps you might like | 你可能喜欢的更多应用 |
| `explore_apps_empty` | No apps to show right now. Check back later! | 暂时没有可显示的应用，请稍后再来看看！ |
| `explore_apps_open_in_play` | Open in Google Play | 在 Google Play 中打开 |

### 8.1 Privacy Policy and User Agreement wording (AC-P1)

`eula_line_addition` and `privacy_policy_line_1` are rewritten; `privacy_policy_line_2` and `privacy_policy_line_3` are new and rendered by two new `Text` blocks in `EulaScreen` (after `privacy_policy_line_1`). The existing zh strings for these keys are already Chinese and are replaced. All claims below must stay true for the shipped build (no advertising ID after PRIV-5; collection only after acceptance per AC-F4).

| Key | `values` |
|-----|----------|
| `eula_line_addition` | This software is for learning and communication purposes and does not provide Internet information services. The network is used only to load the list of promoted apps and to send anonymous usage and crash diagnostics (see the Privacy Policy below). |
| `privacy_policy_line_1` | Your videos, GIFs and photos are processed on your device and are never uploaded. |
| `privacy_policy_line_2` | To show the list of other apps and to improve Easy GIF, the app connects to the Internet and uses Google's Firebase services. They collect a random installation identifier, anonymous usage events (for example, that the "Explore more apps" screen was opened), and crash reports with basic device and app information such as device model, Android version, app version and approximate region. This data is not linked to your name or account, and the app does not collect your advertising ID. |
| `privacy_policy_line_3` | Data collection starts only after you agree to this agreement. For how Firebase handles this data, see firebase.google.com/support/privacy. |

| Key | `values-zh` |
|-----|-------------|
| `eula_line_addition` | 本软件供学习交流使用，不提供互联网信息服务。网络仅用于加载“更多应用”列表以及发送匿名的使用与崩溃诊断数据（详见下方《隐私政策》）。 |
| `privacy_policy_line_1` | 您的视频、GIF 和照片均在设备本地处理，不会被上传。 |
| `privacy_policy_line_2` | 为了展示其他应用列表并改进本软件，本软件会连接网络并使用 Google 的 Firebase 服务。这些服务会收集：随机生成的安装标识符、匿名的使用事件（例如打开了“探索更多应用”页面），以及包含基本设备与应用信息（如设备型号、Android 版本、应用版本和大致所在地区）的崩溃报告。这些数据不会与您的姓名或账号关联，本软件也不会收集您的广告标识符。 |
| `privacy_policy_line_3` | 只有在您同意本协议之后才会开始收集数据。有关 Firebase 如何处理这些数据，请参阅 firebase.google.com/support/privacy。 |

Unchanged: `eula_line_1`, `eula_line_2`, `eula_line_3`, `_eula_`, `_privacy_policy_`, `you_have_read_agreed_eula_to_withdraw`. The en/zh `eula_line_2` currently name different developers; that is outside this feature and left as is.

---

## 9. User Stories

- **US-E1** As a user who likes Easy GIF, I want to find the developer's other apps in one place so I can try them.
- **US-E2** As a developer, I want to change the promoted apps without shipping a release.
- **US-E3** As a user on a flaky connection, I still want to see the apps I saw last time instead of an empty sheet.
- **US-A1** As the developer, I want to know how many people open the sheet so I can judge whether the feature is worth keeping.
- **US-P1** As a user, I want to be told clearly what the app now collects and to agree before anything is collected.

---

## 10. Non-Functional Requirements

- APK size growth from Firebase + Compose grid is measured and recorded in the release notes of the task (no hard cap set).
- No work on the main thread beyond view composition and intent launch.
- The sheet must survive configuration changes (rotation, dark/light, font scale) without refetching more than once per open.

---

## 11. Open Questions

| # | Question | Status / proposed default |
|---|----------|-----------|
| Q1 | How does the Compose grid load images with Glide? | **Resolved (2026-12-06):** `AndroidView` wrapping an `ImageView` per tile (same pattern as `FileSavedScreen`), no new dependency. |
| Q2 | What is in the bundled default list? | **Resolved (2026-12-06):** the 8-entry list in `api.md` §3, supplied by the developer. |
| Q3 | Add `explore_app_clicked` with a `package_id` param? | **Resolved (2026-12-06):** not included. |
| Q4 | The project is GPL-3.0 and the Firebase SDKs are proprietary. Is that acceptable for this project's distribution? | **Decided (2026-12-06): keep Firebase; the license question must be resolved before release.** Git history shows other copyright holders besides the developer, so the developer alone cannot grant a linking exception for the whole codebase. Needed: legal advice and/or the other contributors' consent to a GPLv3 §7 additional permission covering the Firebase SDKs. If that cannot be obtained, fall back to dropping the Firebase SDKs (this would require rewriting these docs). Not legal advice. Blocks REL-1, not implementation. |
| Q5 | Commit `google-services.json`? | **Resolved (2026-12-06):** keep it out of git. The developer supplies the file when implementation asks for it (needed no later than FB-5). |
| Q6 | Firebase Analytics adds the advertising-ID permission; Easy GIF is ad-free. Remove it? | **Decided (2026-12-06): remove it.** Use `tools:node="remove"` for `com.google.android.gms.permission.AD_ID` and answer "No" in Play Console's advertising ID declaration. Analytics events, Crashlytics and Remote Config do not depend on it; verify in DebugView on a device, and check the live Firebase and Play pages at filing time. **Extended (2026-12-09):** also remove `android.permission.ACCESS_ADSERVICES_ATTRIBUTION` and `android.permission.ACCESS_ADSERVICES_AD_ID`, which the SDK merges in as well. |
