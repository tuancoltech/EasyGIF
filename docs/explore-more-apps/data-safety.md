# Release Gate — Google Play Console and Data Safety

> **Do not publish a build that contains Firebase until every box below is ticked.**
> Google's rules below were read on 2026-12-09. Check the linked pages again on the day you file.

## 1. Data safety form

Declare these as **collected**. Firebase processes them for us as a service provider, which Google Play does not count as **sharing**. Firebase sends data over HTTPS, so answer that it is encrypted in transit.

| Category | Data type | What sends it |
|----------|-----------|---------------|
| Device or other IDs | Device or other IDs | Firebase installation ID, Analytics app-instance ID, Crashlytics installation UUID |
| App activity | App interactions | Analytics events (screen views, sessions, `explore_apps_opened`) |
| App info and performance | Crash logs | Crashlytics |
| App info and performance | Diagnostics | Crashlytics device and app state |
| Location | Approximate location | Analytics infers it from the IP address |

- [ ] Declare the five data types above.
- [ ] For each type, answer purpose, required or optional, and deletion. Suggested purpose: Analytics. The app offers no way to turn collection off after the agreement is accepted, so the data is **required**. Whether users can request deletion is your decision.

## 2. Advertising ID declaration

- [ ] Answer **No**. The manifest removes the advertising permissions and turns advertising ID collection off.

## 3. Ads declaration

- [ ] Keep "Contains ads" at **No**. Google's guidance treats a "More Apps" section in a menu, leading to your other apps, as not being ads.

Check this answer again if the list becomes a banner or widget (Google counts that as ads), or if it ever includes another developer's app (the guidance does not cover that).

## 4. Store listing and privacy policy

- [ ] Remove any listing text that says the app is offline, needs no Internet or permissions, or collects no data.
- [ ] Make sure the privacy policy page linked in Play Console matches the in-app text (`spec.md` §8.1).

## Also blocking the release (tracked in `tasks.md`)

- **Q4:** the GPL-3.0 license question for the Firebase SDKs.
- **DATA-4:** the `promoted_apps` parameter must be published in the Firebase console.

## Sources

- [Data safety form](https://support.google.com/googleplay/android-developer/answer/10787469)
- [Firebase data disclosure](https://firebase.google.com/docs/android/play-data-disclosure)
- [Google Analytics data collected automatically](https://support.google.com/analytics/answer/11582702)
- [Ads declaration](https://support.google.com/googleplay/android-developer/answer/9859455)
