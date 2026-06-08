import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:anemiaguard_mobile/core/storage/app_database.dart';
import 'package:anemiaguard_mobile/core/storage/visit_dao.dart';
import 'package:anemiaguard_mobile/features/promotor/models/nino_model.dart';
import 'package:anemiaguard_mobile/features/promotor/nueva_visita/nueva_visita_notifier.dart';

class MockVisitDao    extends Mock implements VisitDao {}
class MockAppDatabase extends Mock implements AppDatabase {}
class FakeLocalVisitsCompanion extends Fake implements LocalVisitsCompanion {}

const _nino = NinoModel(id: 'n-1', nombres: 'Ana', apellidos: 'García');

void main() {
  late MockVisitDao     dao;
  late MockAppDatabase  db;
  late ProviderContainer container;

  setUpAll(() {
    registerFallbackValue(FakeLocalVisitsCompanion());
  });

  setUp(() {
    dao = MockVisitDao();
    db  = MockAppDatabase();
    when(() => db.visitDao).thenReturn(dao);
    container = ProviderContainer(overrides: [dbProvider.overrideWithValue(db)]);
  });
  tearDown(() => container.dispose());

  test('canSave is false without nino and image', () {
    container.listen(nuevaVisitaProvider, (_, __) {});
    expect(container.read(nuevaVisitaProvider).canSave, isFalse);
  });

  test('canSave is true with nino and image', () {
    container.listen(nuevaVisitaProvider, (_, __) {});
    final notifier = container.read(nuevaVisitaProvider.notifier);
    notifier.selectNino(_nino);
    notifier.setImagePath('/tmp/img.jpg');
    expect(container.read(nuevaVisitaProvider).canSave, isTrue);
  });

  test('guardar returns false without required fields', () async {
    container.listen(nuevaVisitaProvider, (_, __) {});
    final ok = await container.read(nuevaVisitaProvider.notifier).guardar();
    expect(ok, isFalse);
  });

  test('guardar calls dao.upsert and returns true', () async {
    when(() => dao.upsert(any())).thenAnswer((_) async {});
    container.listen(nuevaVisitaProvider, (_, __) {});
    final notifier = container.read(nuevaVisitaProvider.notifier);
    notifier.selectNino(_nino);
    notifier.setImagePath('/tmp/img.jpg');
    notifier.setPeso(10.5);
    notifier.setTalla(75.0);
    final ok = await notifier.guardar();
    expect(ok, isTrue);
    verify(() => dao.upsert(any())).called(1);
  });

  test('guardar on dao failure returns false with AsyncError', () async {
    when(() => dao.upsert(any())).thenThrow(Exception('db error'));
    container.listen(nuevaVisitaProvider, (_, __) {});
    final notifier = container.read(nuevaVisitaProvider.notifier);
    notifier.selectNino(_nino);
    notifier.setImagePath('/tmp/img.jpg');
    final ok = await notifier.guardar();
    expect(ok, isFalse);
    expect(container.read(nuevaVisitaProvider).saveState, isA<AsyncError>());
  });
}
