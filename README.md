> #### English

# Easy GIF

Easy GIF is a simple and easy-to-use video to GIF tool for Android.

Latest version: `2026.11.01`

---

## Features

- Video to GIF conversion with fully customizable export settings
- Export as **animated GIF** or **animated WebP**
- Video editing: crop, trim, speed control, reverse playback
- Add text overlays with custom font, style, color, and rotation
- Background removal (chroma key / colour key)
- Video stabilization
- Real-time **file size estimation** before exporting — shows both GIF and WebP sizes side-by-side
- GIF split: extract and save individual frames from any GIF
- GIF to video conversion
- Motion Photo (`.mvimg`) to GIF conversion
- Resolution, frame rate, color quality, and clarity controls
- Preview before export
- **Explore more apps**: a list of the developer's other apps, opened from About, that links to their Google Play pages

---

## Privacy

- Your videos, GIFs and photos are processed on your device and are never uploaded.
- The app uses Google's Firebase services (Analytics, Crashlytics and Remote Config) to load the "Explore more apps" list and to send anonymous usage events and crash reports. They collect a random installation identifier, anonymous usage events, and crash reports with basic device and app information. They are not linked to your name or account, and the app does not collect your advertising ID.
- Analytics and crash reporting start only after you accept the User Agreement. Debug builds never send them.
- If Remote Config cannot be reached, the app shows the list of apps bundled with it (`app/src/main/res/xml/remote_config_defaults.xml`).

---

## Screenshots

<img src="assets/en/img1.webp" width="240"/> <img src="assets/en/img2.webp" width="240"/> <img src="assets/en/img3.webp" width="240"/> <img src="assets/en/img6.webp" width="240"/>

---

## Praise wall

<img src="assets/en/img11.webp" width="480"/>

(The text in this image was translated from Simplified Chinese by AI.)

---

## For Developers

### Architecture

Easy GIF follows the **MVVM** pattern for all new features.

```
app/
├── analytics/          # Analytics interface, AnalyticsEvent, Firebase tracker, FirebaseConsent
├── data/               # FileSizeEstimator interface & implementation
├── explore/            # "Explore more apps": Remote Config repository, ViewModel, Compose sheet
├── model/              # OutputFormat, WebpQuality, EstimationState
├── toolbox/            # Pure utility helpers: FileTools, MediaTools, Toolbox
├── ui/
│   └── videotogif/     # VideoToGifExportOptionsViewModel
└── *.kt                # Activities, Fragments, TaskBuilders
```

- UI state is exposed as `StateFlow`, consumed via `lifecycleScope` in Activities/Fragments.
- Background work (FFmpeg encoding, file I/O, size estimation) runs on `Dispatchers.IO` via Kotlin Coroutines.
- `TaskBuilderVideoToGif` is a serialisable data class that carries all export parameters and builds the FFmpeg command strings.
- Existing Activity-based code is not subject to MVVM refactoring unless explicitly required.

### Tech Stack

| Library | Version | Purpose |
|---|---|---|
| Kotlin | 2.3.20 | Language |
| FFmpegKit | local `.aar` | Video/image encoding, frame extraction |
| Gifsicle | native `.so` | GIF lossy compression & optimisation |
| Glide | 4.16.0 | GIF & image preview loading |
| Coroutines | 1.9.0 | Async & background work |
| Lifecycle / ViewModel | 2.8.7 | MVVM state management |
| Material Components | 1.14.0-beta01 | UI components & theming |
| Android Image Cropper | 4.5.0 | Crop UI |
| MMKV | 2.4.0 | Key-value preferences |
| Firebase BoM | 35.2.0 | Analytics, Crashlytics, Remote Config |

### Requirements

| | |
|---|---|
| Min SDK | 29 (Android 10) |
| Target SDK | 36 (Android 16) |
| Compile SDK | 36 |
| Java | 17 |

### Build

#### Firebase setup

The app uses Firebase (Analytics, Crashlytics and Remote Config), so Gradle needs a `google-services.json` file. It is not committed to this repository, and builds and unit tests fail without it.

1. In the [Firebase console](https://console.firebase.google.com/), create a project (or open your own).
2. Register two Android apps in it: `com.nht.gif` (release) and `com.nht.gif.debug` (debug).
3. Download `google-services.json` after both are registered and save it as `app/google-services.json`.

Then build:

```bash
./gradlew assembleDebug
```

> FFmpegKit and Gifsicle are bundled as local `.aar` and `.so` files — no additional setup required.

#### Publishing to Google Play

[fastlane](https://fastlane.tools) uploads the store listing (`fastlane/metadata/android/`) and internal test builds. It needs the Ruby version in `.ruby-version` and a Play service account key at `~/.config/easygif/play-key.json` (or the path in `PLAY_JSON_KEY`). Never commit that key.

```bash
bundle install
bundle exec fastlane listing validate_only:true  # check the texts, publish nothing
bundle exec fastlane listing                     # publish the texts
bundle exec fastlane internal                    # upload a draft to internal testing
```

`listing` picks a release by itself (production first), because fastlane needs one even to upload
text. To choose it, add `track:internal` or `version_code:202612001`.

---

## Copyright

沈科光 ([tasy5kg@qq.com](mailto:tasy5kg@qq.com)). 2022–2024.

This project is licensed under the [GPL-3.0 license](/COPYING).

Modified by Tuan Nguyen ([tuancoltech@gmail.com](mailto:tuancoltech@gmail.com)) on 2026.
