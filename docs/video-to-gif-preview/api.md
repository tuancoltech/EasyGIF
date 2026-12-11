# Video-to-GIF Export Preview — API

## `PreviewController`

```kotlin
class PreviewController(frame: Bitmap, cropParams: CropParams)
```

| Member | Description |
|---|---|
| `suspend fun render(taskBuilder: TaskBuilderVideoToGifForPreview): Bitmap?` | Renders the preview for `taskBuilder` on a single background thread. |
| `suspend fun clear()` | Clears both caches and wipes the preview cache directory. |

### `render` results

| Returns | Condition |
|---|---|
| `Bitmap` | Pipeline succeeded; the bitmap is cached for identical `taskBuilder` values. |
| `null` | A stage output was missing/unreadable (decode failed). Nothing is cached and the next call re-runs every stage. |

Throws `CancellationException` if the calling coroutine is canceled (e.g., superseded by a newer render).

## `CropParams.scaledTo(frameW, frameH, srcW, srcH): CropParams`

Re-maps a crop expressed in a `srcW`x`srcH` space onto a `frameW`x`frameH` frame by per-axis scaling,
then clamps so `x >= 0`, `y >= 0`, `w >= 1`, `h >= 1`, `x + w <= frameW`, `y + h <= frameH`.
Returns `this` unchanged when the sizes are equal.

## `parseCustomShortLength(text: String): Int`

Converts the custom resolution field's text into a short-side pixel count. Returns 240 if `text` is
not a positive whole number; otherwise returns that number, rounded up to the next even number if
it is odd. Never throws. The caller clamps the result to the crop size.
