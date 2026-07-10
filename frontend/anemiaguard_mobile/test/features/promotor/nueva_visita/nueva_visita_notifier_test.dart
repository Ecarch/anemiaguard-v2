import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:anemiaguard_mobile/core/network/api_client.dart';
import 'package:anemiaguard_mobile/core/storage/app_database.dart';
import 'package:anemiaguard_mobile/core/storage/visit_dao.dart';
import 'package:anemiaguard_mobile/features/promotor/models/nino_model.dart';
import 'package:anemiaguard_mobile/features/promotor/nueva_visita/nueva_visita_notifier.dart';

class MockVisitDao    extends Mock implements VisitDao {}
class MockAppDatabase extends Mock implements AppDatabase {}
class MockApiClient   extends Mock implements ApiClient {}
class FakeLocalVisitsCompanion extends Fake implements LocalVisitsCompanion {}

const _nino = NinoModel(id: 'n-1', nombres: 'Ana', apellidos: 'García');

// ── Helpers ─────────────────────────────────────────────────────────────────

Map<String, dynamic> _uploadOk({
  bool valid = true,
  double score = 0.85,
  List<String> failed = const [],
}) =>
    {
      'valid':           valid,
      'qualityScore':    score,
      'analisisEncolado': true,
      'failedReasons':   failed,
    };

Map<String, dynamic> _iaResult({
  String estado = 'CLASIFICADO',
  String? pallor,
  String? risk,
  String? confiabilidad,
  bool?   recaptura,
}) =>
    {
      'estado':              estado,
      if (pallor != null) 'pallorLevel':        pallor,
      if (risk != null)   'riskLevel':          risk,
      if (confiabilidad != null) 'confiabilidadNivel': confiabilidad,
      if (recaptura != null)     'sugerirRecaptura':   recaptura,
    };

// ── Tests ────────────────────────────────────────────────────────────────────

void main() {
  late MockVisitDao     dao;
  late MockAppDatabase  db;
  late MockApiClient    api;
  late ProviderContainer container;

  setUpAll(() => registerFallbackValue(FakeLocalVisitsCompanion()));

  setUp(() {
    dao = MockVisitDao();
    db  = MockAppDatabase();
    api = MockApiClient();
    when(() => db.visitDao).thenReturn(dao);
    container = ProviderContainer(overrides: [
      dbProvider.overrideWithValue(db),
      apiClientProvider.overrideWithValue(api),
    ]);
  });
  tearDown(() => container.dispose());

  // ── Estado inicial ────────────────────────────────────────────────────────

  test('canSave es false sin niño ni imagen', () {
    container.listen(nuevaVisitaProvider, (_, __) {});
    expect(container.read(nuevaVisitaProvider).canSave, isFalse);
  });

  test('canSave es true con niño e imagen', () {
    container.listen(nuevaVisitaProvider, (_, __) {});
    final n = container.read(nuevaVisitaProvider.notifier);
    n.selectNino(_nino);
    n.setImagePath('/tmp/img.jpg');
    expect(container.read(nuevaVisitaProvider).canSave, isTrue);
  });

  test('reset limpia todo el estado', () {
    container.listen(nuevaVisitaProvider, (_, __) {});
    final n = container.read(nuevaVisitaProvider.notifier);
    n.selectNino(_nino);
    n.setPeso(10.0);
    n.setTalla(75.0);
    n.setImagePath('/tmp/img.jpg');
    n.reset();
    final s = container.read(nuevaVisitaProvider);
    expect(s.ninoSeleccionado, isNull);
    expect(s.imagePath, isNull);
    expect(s.peso, isNull);
  });

  test('guardarYSubir devuelve false sin campos requeridos', () async {
    container.listen(nuevaVisitaProvider, (_, __) {});
    final ok = await container.read(nuevaVisitaProvider.notifier).guardarYSubir();
    expect(ok, isFalse);
  });

  // ── Online — happy path ───────────────────────────────────────────────────

  group('guardarYSubir — path online', () {
    setUp(() {
      when(() => api.createVisita(any()))
          .thenAnswer((_) async => {'id': 'visit-uuid-1'});
      when(() => dao.upsert(any())).thenAnswer((_) async {});
    });

    test('retorna true y setea uploadResult', () async {
      when(() => api.uploadImagen(
            visitaId:  any(named: 'visitaId'),
            imagePath: any(named: 'imagePath'),
          )).thenAnswer((_) async => _uploadOk());
      when(() => api.getResultadoIa(any()))
          .thenAnswer((_) async => {'estado': 'PENDIENTE_IA'});

      container.listen(nuevaVisitaProvider, (_, __) {});
      final n = container.read(nuevaVisitaProvider.notifier);
      n.selectNino(_nino);
      n.setImagePath('/tmp/img.jpg');

      final ok = await n.guardarYSubir();

      expect(ok, isTrue);
      final r = container.read(nuevaVisitaProvider).uploadResult;
      expect(r, isNotNull);
      expect(r!.visitaId, 'visit-uuid-1');
      expect(r.imageValid, isTrue);
      expect(r.qualityScore, closeTo(0.85, 0.001));
      expect(r.analisisEncolado, isTrue);
    });

    // HU-08 — razones de fallo de calidad ─────────────────────────────────

    test('HU-08: failedReasons propagados cuando imagen no es válida', () async {
      when(() => api.uploadImagen(
            visitaId:  any(named: 'visitaId'),
            imagePath: any(named: 'imagePath'),
          )).thenAnswer((_) async => _uploadOk(
            valid:  false,
            score:  0.30,
            failed: ['imagen muy oscura', 'ojo no detectado'],
          ));
      when(() => api.getResultadoIa(any()))
          .thenAnswer((_) async => {'estado': 'SIN_DATOS_IA'});

      container.listen(nuevaVisitaProvider, (_, __) {});
      final n = container.read(nuevaVisitaProvider.notifier);
      n.selectNino(_nino);
      n.setImagePath('/tmp/img.jpg');
      await n.guardarYSubir();

      final r = container.read(nuevaVisitaProvider).uploadResult!;
      expect(r.imageValid, isFalse);
      expect(r.qualityScore, closeTo(0.30, 0.001));
      expect(r.failedReasons, ['imagen muy oscura', 'ojo no detectado']);
    });

    test('HU-08: failedReasons vacío cuando imagen es válida', () async {
      when(() => api.uploadImagen(
            visitaId:  any(named: 'visitaId'),
            imagePath: any(named: 'imagePath'),
          )).thenAnswer((_) async => _uploadOk());
      when(() => api.getResultadoIa(any()))
          .thenAnswer((_) async => {'estado': 'PENDIENTE_IA'});

      container.listen(nuevaVisitaProvider, (_, __) {});
      final n = container.read(nuevaVisitaProvider.notifier);
      n.selectNino(_nino);
      n.setImagePath('/tmp/img.jpg');
      await n.guardarYSubir();

      final r = container.read(nuevaVisitaProvider).uploadResult!;
      expect(r.failedReasons, isEmpty);
    });

    // HU-10 — pallor + risk ────────────────────────────────────────────────

    test('HU-10: pallorLevel y riskLevel extraídos del resultado CLASIFICADO', () async {
      when(() => api.uploadImagen(
            visitaId:  any(named: 'visitaId'),
            imagePath: any(named: 'imagePath'),
          )).thenAnswer((_) async => _uploadOk());
      when(() => api.getResultadoIa(any())).thenAnswer((_) async => _iaResult(
            pallor: 'moderado',
            risk:   'ALTO',
            confiabilidad: 'media',
            recaptura: false,
          ));

      container.listen(nuevaVisitaProvider, (_, __) {});
      final n = container.read(nuevaVisitaProvider.notifier);
      n.selectNino(_nino);
      n.setImagePath('/tmp/img.jpg');
      await n.guardarYSubir();

      final r = container.read(nuevaVisitaProvider).uploadResult!;
      expect(r.hasFullResult, isTrue);
      expect(r.pallorLevel, 'moderado');
      expect(r.riskLevel, 'ALTO');
    });

    // HU-11 — confiabilidad ───────────────────────────────────────────────

    test('HU-11: confiabilidadNivel baja activa sugerirRecaptura', () async {
      when(() => api.uploadImagen(
            visitaId:  any(named: 'visitaId'),
            imagePath: any(named: 'imagePath'),
          )).thenAnswer((_) async => _uploadOk());
      when(() => api.getResultadoIa(any())).thenAnswer((_) async => _iaResult(
            pallor: 'leve',
            risk:   'MODERADO',
            confiabilidad: 'baja',
            recaptura: true,
          ));

      container.listen(nuevaVisitaProvider, (_, __) {});
      final n = container.read(nuevaVisitaProvider.notifier);
      n.selectNino(_nino);
      n.setImagePath('/tmp/img.jpg');
      await n.guardarYSubir();

      final r = container.read(nuevaVisitaProvider).uploadResult!;
      expect(r.confiabilidadNivel, 'baja');
      expect(r.sugerirRecaptura, isTrue);
    });

    test('HU-11: confiabilidadNivel alta no activa sugerirRecaptura', () async {
      when(() => api.uploadImagen(
            visitaId:  any(named: 'visitaId'),
            imagePath: any(named: 'imagePath'),
          )).thenAnswer((_) async => _uploadOk(score: 0.92));
      when(() => api.getResultadoIa(any())).thenAnswer((_) async => _iaResult(
            pallor: 'normal',
            risk:   'NORMAL',
            confiabilidad: 'alta',
            recaptura: false,
          ));

      container.listen(nuevaVisitaProvider, (_, __) {});
      final n = container.read(nuevaVisitaProvider.notifier);
      n.selectNino(_nino);
      n.setImagePath('/tmp/img.jpg');
      await n.guardarYSubir();

      final r = container.read(nuevaVisitaProvider).uploadResult!;
      expect(r.confiabilidadNivel, 'alta');
      expect(r.sugerirRecaptura, isFalse);
    });

    test('HU-11: confiabilidadNivel null cuando estado no es CLASIFICADO', () async {
      when(() => api.uploadImagen(
            visitaId:  any(named: 'visitaId'),
            imagePath: any(named: 'imagePath'),
          )).thenAnswer((_) async => _uploadOk());
      when(() => api.getResultadoIa(any()))
          .thenAnswer((_) async => {'estado': 'PENDIENTE_IA'});

      container.listen(nuevaVisitaProvider, (_, __) {});
      final n = container.read(nuevaVisitaProvider.notifier);
      n.selectNino(_nino);
      n.setImagePath('/tmp/img.jpg');
      await n.guardarYSubir();

      final r = container.read(nuevaVisitaProvider).uploadResult!;
      expect(r.confiabilidadNivel, isNull);
      expect(r.sugerirRecaptura, isNull);
    });

    // dao.upsert llamado en path online ───────────────────────────────────

    test('dao.upsert llamado exactamente una vez en path online', () async {
      when(() => api.uploadImagen(
            visitaId:  any(named: 'visitaId'),
            imagePath: any(named: 'imagePath'),
          )).thenAnswer((_) async => _uploadOk());
      when(() => api.getResultadoIa(any()))
          .thenAnswer((_) async => {'estado': 'PENDIENTE_IA'});

      container.listen(nuevaVisitaProvider, (_, __) {});
      final n = container.read(nuevaVisitaProvider.notifier);
      n.selectNino(_nino);
      n.setImagePath('/tmp/img.jpg');
      await n.guardarYSubir();

      verify(() => dao.upsert(any())).called(1);
    });
  });

  // ── Offline fallback ──────────────────────────────────────────────────────

  group('guardarYSubir — fallback offline', () {
    test('offlineSaved es true cuando createVisita lanza excepción', () async {
      when(() => api.createVisita(any())).thenThrow(Exception('sin red'));
      when(() => dao.upsert(any())).thenAnswer((_) async {});

      container.listen(nuevaVisitaProvider, (_, __) {});
      final n = container.read(nuevaVisitaProvider.notifier);
      n.selectNino(_nino);
      n.setImagePath('/tmp/img.jpg');

      final ok = await n.guardarYSubir();

      expect(ok, isFalse);
      expect(container.read(nuevaVisitaProvider).offlineSaved, isTrue);
      verify(() => dao.upsert(any())).called(1);
    });

    test('AsyncError cuando dao también falla en fallback offline', () async {
      when(() => api.createVisita(any())).thenThrow(Exception('sin red'));
      when(() => dao.upsert(any())).thenThrow(Exception('db error'));

      container.listen(nuevaVisitaProvider, (_, __) {});
      final n = container.read(nuevaVisitaProvider.notifier);
      n.selectNino(_nino);
      n.setImagePath('/tmp/img.jpg');

      await n.guardarYSubir();

      expect(container.read(nuevaVisitaProvider).saveState, isA<AsyncError>());
    });
  });
}
