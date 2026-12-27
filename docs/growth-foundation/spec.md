# Growth Foundation: Specification

## Goal

Help more people find Easy GIF, and measure where they drop off.

## Requirements

### GF-1 Funnel analytics

| Event | When | Parameters |
|---|---|---|
| `import_completed` | A picked or shared file is ready to edit | `source`: `picker`, `share`, `drop`; `type`: `video`, `gif`, `photo` |
| `export_started` | The user starts an export | `format`: `gif`, `webp`, `mp4` |
| `export_succeeded` | The output is saved | `format` |
| `export_failed` | The export ends in an error (not a user cancel) | `format` |
| `file_shared` | The user taps Share on the saved screen | `format` |

- No file names, paths, URIs or media content are ever sent.
- Collection still follows the existing consent rule: release builds, after the agreement is accepted.

### GF-2 Rating prompt

- Uses the Google Play In-App Review API.
- Requested when the saved screen follows the user's second or later successful export.
- Requested at most once every 30 days. Google Play decides whether a dialog appears.
- A failure is silent and never blocks the saved screen.

### GF-3 Share into the app

| Shared type | Result |
|---|---|
| `video/*` | Video editor (current behavior) |
| `image/gif` | A choice between GIF split and GIF to video |
| `image/jpeg`, `image/heic`, `image/heif` | Motion Photo to GIF |

- A file shared while the app is already running is handled the same way.
- A shared file that cannot be read shows a "Couldn't open the shared file" message. The app does not crash, and no `import_completed` event is sent.

### GF-4 Localization

- Add Portuguese, Brazil (`pt-rBR`), Japanese (`ja`), Persian (`fa`) and Spanish (`es`).
- Every string in `values/strings.xml` has an entry in each language, including `values-zh`, unless it is marked `translatable="false"`.
- The language list is provisional until install data by country is reviewed.

### GF-5 Store listing

- Title, short description and full description target "video to GIF".
- Sticker wording is added only when Sticker Studio ships.
- One listing per supported language.

### GF-6 Motion Photo detection

- JPEG and HEIC Motion Photos are accepted.
- The embedded video is found whatever its MP4 or QuickTime brand (`mp42`, `isom`, `qt`, and so on).
- A still photo without a video shows the existing "not a Motion Photo" message.
- The file picker offers JPEG and HEIC. The system photo picker offers all images.
- A HEIC file can also be shared or dropped into the app. The app is not offered for opening photos.
- AVIF is not covered.

## Out of scope

- Ads or paid features.
- Sharing several files at once.
- PNG and other still images (planned with photos to GIF).

## Success measures

Record a baseline for two weeks after release, then compare:

- Store listing conversion rate (Play Console).
- Share of `export_started` that reach `export_succeeded`.
- Day 1 and day 7 retention.
- Average rating and number of ratings.
