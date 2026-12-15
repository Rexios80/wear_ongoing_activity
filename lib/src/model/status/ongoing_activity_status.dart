import 'package:wear_ongoing_activity/src/model/status/status_part.dart';

/// The status of the ongoing activity
class OngoingActivityStatus {
  /// The templates for this ongoing activity
  ///
  /// Status [parts] can be substituted into these templates using hashtags.
  /// For example: `#type#: #time#` will substitute in the [parts] keyed by
  /// `type` and `time`.
  final List<String> templates;

  /// The parts for this ongoing activity, keyed by template placeholder name
  final Map<String, StatusPart> parts;

  /// Constructor
  const OngoingActivityStatus({required this.templates, required this.parts});

  /// Convenience status displaying a single [part]
  OngoingActivityStatus.forPart(StatusPart part)
    : templates = const ['#part#'],
      parts = {'part': part};

  /// To json
  Map<String, Object?> toJson() => {
    'templates': templates,
    'parts': parts.map((name, part) => MapEntry(name, part.toJson())),
  };
}
