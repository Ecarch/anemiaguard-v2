import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:anemiaguard_mobile/core/network/api_client.dart';
import 'package:anemiaguard_mobile/features/medico/atender/atender_notifier.dart';

class MockApiClient extends Mock implements ApiClient {}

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

  test('submit with empty centroSalud returns false', () async {
    container.listen(atenderProvider, (_, __) {});
    final ok = await container
        .read(atenderProvider.notifier)
        .submit(id: 'd1', centroSalud: '   ');
    expect(ok, isFalse);
    verifyNever(() => api.atenderDerivacion(
        id: any(named: 'id'), centroSalud: any(named: 'centroSalud')));
  });

  test('submit calls atenderDerivacion and returns true', () async {
    when(() => api.atenderDerivacion(
            id: 'd1', centroSalud: 'CS Lima Norte'))
        .thenAnswer((_) async {});
    container.listen(atenderProvider, (_, __) {});
    final ok = await container
        .read(atenderProvider.notifier)
        .submit(id: 'd1', centroSalud: 'CS Lima Norte');
    expect(ok, isTrue);
    expect(container.read(atenderProvider).submitState, isA<AsyncData>());
    verify(() => api.atenderDerivacion(
        id: 'd1', centroSalud: 'CS Lima Norte')).called(1);
  });

  test('submit on api failure returns false with AsyncError', () async {
    when(() => api.atenderDerivacion(
            id: any(named: 'id'), centroSalud: any(named: 'centroSalud')))
        .thenThrow(Exception('server error'));
    container.listen(atenderProvider, (_, __) {});
    final ok = await container
        .read(atenderProvider.notifier)
        .submit(id: 'd1', centroSalud: 'CS Lima');
    expect(ok, isFalse);
    expect(container.read(atenderProvider).submitState, isA<AsyncError>());
  });
}
