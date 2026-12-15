## 0.2.0

- **Breaking:** Changes `OngoingActivityStatus.parts` from `List<StatusPart>` to `Map<String, StatusPart>` and removes `name` from `StatusPart`
- **Breaking:** Makes `TextPart(text)` take a positional `text` argument
- **Breaking:** Makes `StatusPart` a `sealed class` (and `TextPart`, `TimerPart`, `StopwatchPart` `final`)
- **Breaking:** Removes deprecated `ForegroundServiceType.none`
- Simplifies `WearOngoingActivity.start` with defaults for `channelId`, `channelName`, and `notificationId`, optional `staticIcon` (defaults to `smallIcon`), optional `title` (defaults to the app name), and optional `contentText`
- Adds `OngoingActivityStatus.forPart` for single-part statuses
- Changes `WearOngoingActivity.update` to return `Future<bool>` (`false` when inactive) instead of throwing `NOT_ONGOING`
- Removes `json_annotation` / `json_serializable` runtime and codegen dependencies
- Fixes 10-second foreground notification deferral on Android 12+ (`FOREGROUND_SERVICE_IMMEDIATE`), adds `contentIntent`, `VISIBILITY_PUBLIC`, and silent notification/channel defaults, and validates drawable lookups
- Replaces `bindService` with a started foreground service lifecycle (`startForegroundService` / `ServiceCompat.startForeground` / `stopForeground`) and fixes `totalDurationMillis` for timers and stopwatches
- Upgrades `androidx.wear:wear-ongoing` to `1.1.1` and removes the deprecated `package` attribute from the plugin manifest
- Documents `res/raw/keep.xml` (and keeps the example app icon) so Android release resource shrinking does not strip ongoing activity drawables

## 0.1.7

- Updates minimum supported SDK version to Flutter 3.44/Dart 3.12.
- Migrates to built-in Kotlin

## 0.1.6

- Upgrades `compileSdkVersion` to 35

## 0.1.5

- Fixes stop call hanging forever

## 0.1.4+2

- Documentation updates

## 0.1.4+1

- Documentation updates

## 0.1.4

- Adds `isOngoing` method to check if an activity is running
- Updates example

## 0.1.3+1

- README updates

## 0.1.3

- Downgrades target SDK to 33 for Play Store submissions
- Default to `ForegroundServiceType.manifest`
- Documentation updates

## 0.1.2

- Formatting fixes for Flutter 3.13.0

## 0.1.1

- Moves required permissions to plugin manifest

## 0.1.0

- Initial release
