import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:anemiaguard_mobile/core/network/api_client.dart';
import 'package:anemiaguard_mobile/features/medico/derivaciones/derivaciones_notifier.dart';

class MockApiClient extends Mock implements ApiClient {}

final _fakePendiente = [
  {'id': 'd1', 'ninoId': 'n1', 'ninoNombre': 'Ana García', 'status': 'PENDIENTE'},
  {'id': 'd2', 'ninoId': 'n2', 'ninoNombre': 'Luis Pérez',  'status': 'PENDIENTE'},
];
final _fakeAtendida = [
  {
    'id': 'd3', 'ninoId': 'n3', 'ninoNombre': 'Rosa Rios',
    'status': 'ATENDIDA', 'centroSalud': 'CS San Juan'
  },
];

void main() {
  late MockApiClient     api;
  late ProviderContainer container;

  setUp(() {
    api = MockApiClient();
    container = ProviderContainer(
      overrides: [apiClientProvider.overrideWithValue(api)],
    );
  });
  tearDown(() => container.dispose());

  test('loads PENDIENTE derivaciones on init', () async {
    when(() => api.getDerivaciones(status: 'PENDIENTE'))
        .thenAnswer((_) async => _fakePendiente);
    container.listen(derivacionesProvider, (_, __) {});
    await Future.delayed(Duration.zero);
    final s = container.read(derivacionesProvider);
    expect(s.isLoading, isFalse);
    expect(s.currentStatus, 'PENDIENTE');
    expect(s.derivaciones.length, 2);
    expect(s.derivaciones.first.isPendiente, isTrue);
  });

  test('filterByStatus ATENDIDA switches list', () async {
    when(() => api.getDerivaciones(status: 'PENDIENTE'))
        .thenAnswer((_) async => _fakePendiente);
    when(() => api.getDerivaciones(status: 'ATENDIDA'))
        .thenAnswer((_) async => _fakeAtendida);
    container.listen(derivacionesProvider, (_, __) {});
    await Future.delayed(Duration.zero);
    await container.read(derivacionesProvider.notifier).filterByStatus('ATENDIDA');
    final s = container.read(derivacionesProvider);
    expect(s.currentStatus, 'ATENDIDA');
    expect(s.derivaciones.length, 1);
    expect(s.derivaciones.first.centroSalud, 'CS San Juan');
  });

  test('api failure sets error', () async {
    when(() => api.getDerivaciones(status: 'PENDIENTE'))
        .thenThrow(Exception('net'));
    container.listen(derivacionesProvider, (_, __) {});
    await Future.delayed(Duration.zero);
    final s = container.read(derivacionesProvider);
    expect(s.isLoading, isFalse);
    expect(s.error, isNotNull);
    expect(s.derivaciones, isEmpty);
  });

  test('refresh reloads with current status', () async {
    when(() => api.getDerivaciones(status: 'PENDIENTE'))
        .thenAnswer((_) async => _fakePendiente);
    container.listen(derivacionesProvider, (_, __) {});
    await Future.delayed(Duration.zero);
    await container.read(derivacionesProvider.notifier).refresh();
    verify(() => api.getDerivaciones(status: 'PENDIENTE')).called(2);
  });
}
