# Growth Foundation: API

## Analytics

Package `com.nht.gif.analytics`. `Analytics.track(event)` is unchanged.

```kotlin
enum class ImportSource { PICKER, SHARE, DROP }

enum class MediaType { VIDEO, GIF, PHOTO }

enum class ExportFormat { GIF, WEBP, MP4 }

sealed interface AnalyticsEvent {
  val name: String
  val params: Map<String, String>

  data class ImportCompleted(val source: ImportSource, val type: MediaType) : AnalyticsEvent
  data class ExportStarted(val format: ExportFormat) : AnalyticsEvent
  data class ExportSucceeded(val format: ExportFormat) : AnalyticsEvent
  data class ExportFailed(val format: ExportFormat) : AnalyticsEvent
  data class FileShared(val format: ExportFormat) : AnalyticsEvent
}
```

- Parameter keys are `source`, `type` and `format`.
- Parameter values are the lowercase enum names.
- `ExploreAppsOpened` is unchanged.

## Share routing

Package `com.nht.gif.share`.

```kotlin
enum class SharedDestination { VIDEO, GIF, MOTION_PHOTO, UNSUPPORTED }

object ShareRouter {
  val MOTION_PHOTO_TYPES: List<String>
  fun route(mimeType: String?): SharedDestination
}
```

| `mimeType` | Result |
|---|---|
| starts with `video/` | `VIDEO` |
| `image/gif` | `GIF` |
| `image/jpeg`, `image/heic`, `image/heif` | `MOTION_PHOTO` |
| anything else, or `null` | `UNSUPPORTED` |

Matching ignores letter case.

## Motion Photo detection

Package `com.nht.gif.motionphoto`.

```kotlin
object MotionPhotoParser {
  fun findVideoStart(bytes: ByteArray): Int?
}
```

Returns the offset of the first byte of the embedded video, or `null` if there is none. A match is a
box at an offset above 0 where:

- its type is `ftyp`, and its size is a multiple of 4 from 16 to 256;
- its major brand is four printable ASCII characters;
- another box header follows it inside the file, with a printable type.

It never throws, whatever the input.

## Rating prompt

Package `com.nht.gif.review`.

```kotlin
class ReviewPolicy {
  fun isDue(successCount: Int, lastRequestedAtMillis: Long?, nowMillis: Long): Boolean
}

interface ReviewStore {
  var successCount: Int
  var lastRequestedAtMillis: Long?
}

interface ReviewRequester {
  suspend fun request(activity: Activity): Boolean
}
```

### `ReviewPolicy.isDue`

True when `successCount >= 2`, and either `lastRequestedAtMillis` is `null` or at least
30 days have passed. A last request time in the future (the clock was moved back) returns false.

### `ReviewStore`

`successCount` starts at 0. `lastRequestedAtMillis` is in milliseconds since the Unix epoch.

### `ReviewRequester.request`

- Call on the main thread.
- Returns true when the Play flow completes. This does not mean a dialog was shown or a rating given.
- Returns false on any Play error and does not throw. Coroutine cancellation is still propagated.
- The caller stores the request time only when the result is true.

## Test cases

| Unit | Cases |
|---|---|
| `ShareRouter` | each row of the table, uppercase input |
| `ReviewPolicy` | counts 1 and 2; never requested; 29 and 30 days; future timestamp |
| `AnalyticsEvent` | name and parameters of every event; names are 40 characters or fewer |
| `MotionPhotoParser` | several brands; HEIC with `mpvd`; still JPEG and HEIC; stray `ftyp` bytes; truncated and empty input |
