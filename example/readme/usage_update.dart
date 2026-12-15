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
