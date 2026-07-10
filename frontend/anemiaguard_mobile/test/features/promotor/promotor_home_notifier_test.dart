import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:anemiaguard_mobile/core/storage/app_database.dart';
import 'package:anemiaguard_mobile/core/storage/visit_dao.dart';
import 'package:anemiaguard_mobile/features/promotor/home/promotor_home_notifier.dart';

class MockVisitDao    extends Mock implements VisitDao {}
class MockAppDatabase extends Mock implements AppDatabase {}

void main() {
  late MockVisitDao     dao;
  late MockAppDatabase  db;
  late ProviderContainer container;

  setUp(() {
    dao = MockVisitDao();
    db  = MockAppDatabase();
    when(() => db.visitDao).thenReturn(dao);
    container = ProviderContainer(
      overrides: [dbProvider.overrideWithValue(db)],
    );
  });
  tearDown(() => container.dispose());

  test('loads pending sync count on init', () async {
    when(() => dao.countUnsynced()).thenAnswer((_) async => 3);
    // Use listen to keep autoDispose provider alive while async _load() runs
    final sub = container.listen(promotorHomeProvider, (_, __) {});
    await pumpEventQueue();
    expect(container.read(promotorHomeProvider).pendingSyncCount, 3);
    expect(container.read(promotorHomeProvider).isLoading, isFalse);
    sub.close();
  });

  test('refresh reloads count', () async {
    when(() => dao.countUnsynced()).thenAnswer((_) async => 0);
    final sub = container.listen(promotorHomeProvider, (_, __) {});
    await pumpEventQueue();
    when(() => dao.countUnsynced()).thenAnswer((_) async => 5);
    await container.read(promotorHomeProvider.notifier).refresh();
    expect(container.read(promotorHomeProvider).pendingSyncCount, 5);
    sub.close();
  });
}
