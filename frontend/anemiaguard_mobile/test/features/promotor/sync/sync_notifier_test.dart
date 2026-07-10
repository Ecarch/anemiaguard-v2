import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:anemiaguard_mobile/core/network/api_client.dart';
import 'package:anemiaguard_mobile/core/storage/app_database.dart';
import 'package:anemiaguard_mobile/core/storage/visit_dao.dart';
import 'package:anemiaguard_mobile/features/promotor/sync/sync_notifier.dart';

class MockVisitDao    extends Mock implements VisitDao {}
class MockApiClient   extends Mock implements ApiClient {}
class MockAppDatabase extends Mock implements AppDatabase {}

/// Creates a [SyncNotifier] with mocked dependencies and a stubbed
/// connectivity result, bypassing any platform-channel calls.
SyncNotifier _makeNotifier({
  required MockVisitDao    dao,
  required MockApiClient   api,
  bool                     isOnline = false,
}) {
  return SyncNotifier(
    dao,
    api,
    connectivityChecker: () async => isOnline,
  );
}

void main() {
  late MockVisitDao    dao;
  late MockApiClient   api;
  late MockAppDatabase db;

  setUp(() {
    dao = MockVisitDao();
    api = MockApiClient();
    db  = MockAppDatabase();
    when(() => db.visitDao).thenReturn(dao);
  });

  test('loads empty pending visits on init', () async {
    when(() => dao.findUnsyncedVisits()).thenAnswer((_) async => []);

    final container = ProviderContainer(overrides: [
      dbProvider.overrideWithValue(db),
      apiClientProvider.overrideWithValue(api),
      syncProvider.overrideWith(
        (ref) => _makeNotifier(dao: dao, api: api, isOnline: false),
      ),
    ]);
    addTearDown(container.dispose);

    container.listen(syncProvider, (_, __) {});
    await Future.delayed(Duration.zero);

    expect(container.read(syncProvider).isLoading, isFalse);
    expect(container.read(syncProvider).pendingVisits, isEmpty);
  });

  test('sync does nothing when no pending visits', () async {
    when(() => dao.findUnsyncedVisits()).thenAnswer((_) async => []);

    final container = ProviderContainer(overrides: [
      dbProvider.overrideWithValue(db),
      apiClientProvider.overrideWithValue(api),
      syncProvider.overrideWith(
        (ref) => _makeNotifier(dao: dao, api: api, isOnline: true),
      ),
    ]);
    addTearDown(container.dispose);

    container.listen(syncProvider, (_, __) {});
    await Future.delayed(Duration.zero);
    await container.read(syncProvider.notifier).sync();

    verifyNever(() => api.syncVisitas(any()));
  });
}
