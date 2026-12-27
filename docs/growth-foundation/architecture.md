# Growth Foundation: Architecture

Decisions live in small classes without Android dependencies, so they can be tested first.
Activities only call them.

## Components

| Component | Package | Responsibility |
|---|---|---|
| `AnalyticsEvent` (extended) | `analytics` | Declares the five funnel events and their typed parameters |
| `ShareRouter` | `share` | Maps a MIME type to a destination |
| `ReviewPolicy` | `review` | Decides whether a rating prompt is due |
| `ReviewStore` | `review` | Holds the success count and last request time (MMKV through `MySettings`) |
| `ReviewRequester` | `review` | Interface over the Google Play In-App Review API |
| `MotionPhotoParser` | `motionphoto` | Finds where the video starts inside a Motion Photo |

## Analytics call sites

| Event | Caller |
|---|---|
| `import_completed` | `MainActivity`, after the input file is copied |
| `export_started` | `VideoToGifPerformerActivity`, `GifToVideoActivity`, on start |
| `export_succeeded` | The same two, once the output is saved |
| `export_failed` | The same two, on error branches only, never on cancel |
| `file_shared` | `FileSavedActivity`, on Share |

Callers use `MyApplication.analytics`. No screen imports a Firebase type.

## Rating prompt flow

1. An export succeeds and `ReviewStore` adds one to the success count.
2. `FileSavedActivity` opens. If it was not opened from the notification, it asks `ReviewPolicy`.
3. `ReviewPolicy` returns true when the count is 2 or more and the last request is at least 30 days old.
4. `ReviewRequester` launches the Play flow and the request time is stored.

The count changes on export, not when the screen opens, so reopening the screen does not inflate it.

## Share flow

`MainActivity` handles the incoming intent in both `onCreate` and `onNewIntent`.
In `onCreate` it does so only when there is no saved state, so a recreated screen does not import twice.

| `ShareRouter` result | Action |
|---|---|
| `Video` | Open `VideoToGifActivity` |
| `Gif` | Show the split or convert choice |
| `MotionPhoto` | Open `ImportMvimgActivity` |
| `Unsupported` | Show the existing import failure message |

The manifest adds `image/gif` to the `SEND` and `VIEW` filters, and `image/jpeg`, `image/heic` and
`image/heif` to `SEND` only, so the app is not offered for opening every photo.

## Motion Photo detection

`MediaTools.extractVideoFromMvimg` reads the file, asks `MotionPhotoParser` where the video starts,
and writes everything from there to the end of the file.

The parser does not rely on the brand or on XMP metadata. It takes the first `ftyp` box that does
not start the file and is followed by another box. A HEIC file starts with its own `ftyp` box, which
is skipped, and the video inside its `mpvd` box is found the same way. Data that older or
non-conforming cameras append after the video is kept, as before.

`MainActivity`'s Motion Photo card passes the accepted types to the file picker and to drag and drop,
so `Toolbox.enableDropFile` takes more than one type for it.

## Localization

Resource files only. No code changes beyond declaring the supported languages.

## Dependencies

`com.google.android.play:review-ktx`, added to `gradle/libs.versions.toml`.

## Testing

Unit tests come first for `ShareRouter`, `ReviewPolicy`, `MotionPhotoParser` and the event names and
parameters. The activity wiring is checked on a device.
