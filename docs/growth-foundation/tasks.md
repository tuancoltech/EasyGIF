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
- [ ] Failing tests for `ReviewPolicy`
- [ ] `ReviewPolicy`, `ReviewStore`, `ReviewRequester`
- [ ] `review-ktx` dependency
- [ ] Calls from export and the saved screen
- [ ] Check through a Play internal testing track

## S4 Localization (GF-4)
- [ ] `pt-rBR`, `ja`, `fa`, `es` strings
- [ ] Right-to-left layout check in Persian
- [ ] Native-speaker review, if available

## S5 Store listing (GF-5)
- [ ] English title, short and full description
- [ ] Translated listings
- [ ] Publish in Play Console (by you)

## Release
- [ ] All unit tests pass
- [ ] Release build check on a device
- [ ] Record baseline measures
