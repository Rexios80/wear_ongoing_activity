# wear_ongoing_activity

Create and maintain ongoing activity notifications on Wear OS

## Getting Started

AndroidManifest.xml

```xml
<!-- Add permissions for the types specified in `foregroundServiceType` below -->
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_HEALTH" />
<uses-permission android:name="android.permission.BODY_SENSORS" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_REMOTE_MESSAGING" />

<application>
    ...
    <service
        android:name="dev.rexios.wear_ongoing_activity.OngoingActivityService"
        android:exported="false"
        android:foregroundServiceType="health|remoteMessaging|..."
        android:stopWithTask="true" />
    ...
</application>
```

Set `android:stopWithTask="false"` if the ongoing activity should keep running when the app is swiped away from Recent Apps.

Icons passed by name should be monochrome drawables in `android/app/src/main/res/drawable`. Because they are resolved dynamically at runtime, Flutter release builds (which enable Android resource shrinking by default) will strip them unless kept in `android/app/src/main/res/raw/keep.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources xmlns:tools="http://schemas.android.com/tools"
    tools:keep="@drawable/ic_ongoing_activity" />
```

Make sure to request notification permission before starting an activity. Also request any permissions required for the specified `foregroundServiceTypes`.

<!-- embedme example/readme/getting_started.dart -->

```dart
import 'package:permission_handler/permission_handler.dart';

void main() {
  [Permission.notification, Permission.sensors].request();
}

```

## Usage

Start an activity

<!-- embedme example/readme/usage_start.dart -->

```dart
import 'package:wear_ongoing_activity/wear_ongoing_activity.dart';

void main() {
  WearOngoingActivity.start(
    category: NotificationCategory.workout,
    // This must be a file in `android/app/src/main/res/drawable`
    smallIcon: 'ic_launcher',
    status: OngoingActivityStatus(
      templates: [
        '#type#: #time#',
      ],
      parts: {
        'type': const TextPart('countup'),
        'time': StopwatchPart(timeZero: DateTime.now()),
      },
    ),
  );
}

```

Use `OngoingActivityStatus.forPart(part)` for single-part statuses. Optional parameters include `staticIcon` (defaults to `smallIcon`), `animatedIcon`, `title` (defaults to the app name), `contentText`, `channelId`, `channelName`, `notificationId`, and `foregroundServiceTypes`.

Update an activity

<!-- embedme example/readme/usage_update.dart -->

```dart
import 'package:wear_ongoing_activity/wear_ongoing_activity.dart';

void main() async {
  final updated = await WearOngoingActivity.update(
    OngoingActivityStatus(
      templates: [
        '#type#: #time#',
      ],
      parts: {
        'type': const TextPart('countdown'),
        'time': TimerPart(
          timeZero: DateTime.now().add(const Duration(minutes: 5)),
        ),
      },
    ),
  );

  if (!updated) {
    // No ongoing activity is currently running
  }
}

```

Stop an activity

<!-- embedme example/readme/usage_stop.dart -->

```dart
import 'package:wear_ongoing_activity/wear_ongoing_activity.dart';

void main() {
  WearOngoingActivity.stop();
}

```
