import 'package:flutter/services.dart';
import 'package:wear_ongoing_activity/wear_ongoing_activity.dart';

/// Handle an ongoing activity on Wear OS.
abstract final class WearOngoingActivity {
  static const _channel = MethodChannel('wear_ongoing_activity');

  /// Start an ongoing activity
  ///
  /// - [category]: The category of the notification
  /// - [smallIcon]: The name of the small icon resource for the notification
  /// - [status]: The status of the ongoing activity
  /// - [staticIcon]: The name of the icon resource to show on the deactivated watch face (defaults to [smallIcon] if omitted)
  /// - [animatedIcon]: The name of the icon resource to show on the activated watch face
  /// - [title]: The title for the notification and ongoing activity (defaults to the app name if omitted)
  /// - [contentText]: Optional content text for the notification
  /// - [channelId]: The id of the notification channel
  /// - [channelName]: The name of the notification channel
  /// - [notificationId]: The id of the notification
  /// - [foregroundServiceTypes]: The types of activities this app performs as a foreground service
  ///
  /// [smallIcon], [staticIcon], and [animatedIcon] must exist in
  /// `android/app/src/main/res/drawable`. Because they are looked up dynamically
  /// by name, apps with Android resource shrinking enabled (default in Flutter
  /// release builds) must keep those drawables in
  /// `android/app/src/main/res/raw/keep.xml` via `tools:keep`.
  static Future<void> start({
    required NotificationCategory category,
    required String smallIcon,
    required OngoingActivityStatus status,
    String? staticIcon,
    String? animatedIcon,
    String? title,
    String? contentText,
    String channelId = 'ongoing_activity',
    String channelName = 'Ongoing Activity',
    int notificationId = 1,
    Set<ForegroundServiceType> foregroundServiceTypes = const {
      ForegroundServiceType.manifest,
    },
  }) => _channel.invokeMethod('start', {
    'channelId': channelId,
    'channelName': channelName,
    'notificationId': notificationId,
    'category': category.value,
    'foregroundServiceType': foregroundServiceTypes.isEmpty
        ? ForegroundServiceType.manifest.value
        : foregroundServiceTypes.fold(0, (v, e) => v | e.value),
    'smallIcon': smallIcon,
    'staticIcon': staticIcon,
    'animatedIcon': animatedIcon,
    'title': title,
    'contentText': contentText,
    ...status.toJson(),
  });

  /// Check if an ongoing activity is running
  static Future<bool> isOngoing() async =>
      await _channel.invokeMethod<bool>('isOngoing') ?? false;

  /// Update an ongoing activity with a new [status]
  ///
  /// Returns `true` if an active ongoing activity was updated, or `false` if
  /// no ongoing activity is running.
  static Future<bool> update(OngoingActivityStatus status) async =>
      await _channel.invokeMethod<bool>('update', status.toJson()) ?? false;

  /// Clear an ongoing activity
  static Future<void> stop() => _channel.invokeMethod('stop');
}
