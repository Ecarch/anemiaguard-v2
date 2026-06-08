import 'package:intl/intl.dart';

class DateFormatter {
  static final _short = DateFormat('dd/MM/yyyy');

  static String short(DateTime dt) => _short.format(dt);

  static String? fromString(String? s) {
    if (s == null || s.isEmpty) return null;
    try {
      return short(DateTime.parse(s));
    } catch (_) {
      return s;
    }
  }
}
