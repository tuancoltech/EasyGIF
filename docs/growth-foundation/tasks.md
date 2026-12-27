# Growth Foundation: Tasks

Each story ends with passing unit tests and one commit.

## S1 Funnel analytics (GF-1)
- [x] Failing tests for the new events
- [x] `AnalyticsEvent` and its enums
- [x] Calls from import, export and share
- [x] Check on a device that events are logged and uploaded

## S2 Share into the app (GF-3)
- [x] Failing tests for `ShareRouter`
- [x] `ShareRouter`
- [x] `MainActivity`: `onNewIntent` and the GIF choice
- [x] Manifest filters
- [x] Device check: app closed and app already open

## S3 Rating prompt (GF-2)
- [x] Failing tests for `ReviewPolicy`
- [x] `ReviewPolicy`, `ReviewStore`, `ReviewRequester`
- [x] `review-ktx` dependency
- [x] Calls from export and the saved screen
- [ ] Check through a Play internal testing track

## S4 Localization (GF-4)
- [x] `pt-rBR`, `ja`, `fa`, `es` strings
- [x] Right-to-left layout check in Persian
- [ ] Native-speaker review, if available

## S5 Store listing (GF-5)
- [x] English title, short and full description
- [x] Translated listings
- [ ] Publish in Play Console (by you)

## S6 Motion Photo detection (GF-6)
- [x] Failing tests for `MotionPhotoParser` and the HEIC routes
- [x] `MotionPhotoParser`, used by `MediaTools`
- [x] `ShareRouter` and manifest filters for HEIC
- [x] Picker and drag and drop accept HEIC
- [ ] Device check with a real JPEG and HEIC Motion Photo

## Release
- [ ] All unit tests pass
- [ ] Release build check on a device
- [ ] Record baseline measures
