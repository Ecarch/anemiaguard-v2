import 'package:flutter_test/flutter_test.dart';
import 'package:anemiaguard_mobile/core/utils/date_formatter.dart';

void main() {
  test('short formats DateTime to dd/MM/yyyy', () {
    expect(DateFormatter.short(DateTime(2024, 1, 5)), '05/01/2024');
  });

  test('fromString parses ISO date string', () {
    expect(DateFormatter.fromString('2024-03-07'), '07/03/2024');
  });

  test('fromString returns null for null input', () {
    expect(DateFormatter.fromString(null), isNull);
  });
}
