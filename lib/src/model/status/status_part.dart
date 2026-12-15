/// Base class for status parts
sealed class StatusPart {
  /// Constructor
  const StatusPart();

  /// To json
  Map<String, Object?> toJson();
}

/// A text part
final class TextPart extends StatusPart {
  /// The text
  final String text;

  /// Constructor
  const TextPart(this.text);

  @override
  Map<String, Object?> toJson() => {'type': 'text', 'text': text};
}

/// Base class for timer or stopwatch parts
sealed class TimerOrStopwatchPart extends StatusPart {
  /// Timestamp of the time at which this timer or stopwatch started running
  final DateTime timeZero;

  /// Timestamp of the time when this timer or stopwatch was paused
  final DateTime? pausedAt;

  /// Total duration of this timer or stopwatch, useful to display as a progress bar or similar
  final Duration? totalDuration;

  /// Constructor
  const TimerOrStopwatchPart({
    required this.timeZero,
    this.pausedAt,
    this.totalDuration,
  });

  @override
  Map<String, Object?> toJson() => {
    'type': switch (this) {
      TimerPart() => 'timer',
      StopwatchPart() => 'stopwatch',
    },
    'timeZeroMillis': timeZero.millisecondsSinceEpoch,
    'pausedAtMillis': pausedAt?.millisecondsSinceEpoch,
    'totalDurationMillis': totalDuration?.inMilliseconds,
  };
}

/// A timer part
final class TimerPart extends TimerOrStopwatchPart {
  /// Constructor
  const TimerPart({
    required super.timeZero,
    super.pausedAt,
    super.totalDuration,
  });
}

/// A stopwatch part
final class StopwatchPart extends TimerOrStopwatchPart {
  /// Constructor
  const StopwatchPart({
    required super.timeZero,
    super.pausedAt,
    super.totalDuration,
  });
}
