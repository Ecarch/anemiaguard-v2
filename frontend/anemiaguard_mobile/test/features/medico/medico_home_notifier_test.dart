import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:anemiaguard_mobile/core/network/api_client.dart';
import 'package:anemiaguard_mobile/features/medico/home/medico_home_notifier.dart';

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

  test('loads pending count on init', () async {
    when(() => api.getDerivaciones(status: 'PENDIENTE'))
        .thenAnswer((_) async => [
              {'id': '1', 'ninoId': 'n1', 'status': 'PENDIENTE'},
              {'id': '2', 'ninoId': 'n2', 'status': 'PENDIENTE'},
            ]);
    container.listen(medicoHomeProvider, (_, __) {});
    await Future.delayed(Duration.zero);
    expect(container.read(medicoHomeProvider).pendingCount, 2);
    expect(container.read(medicoHomeProvider).isLoading, isFalse);
  });

  test('api failure sets pendingCount to 0', () async {
    when(() => api.getDerivaciones(status: 'PENDIENTE'))
        .thenThrow(Exception('net'));
    container.listen(medicoHomeProvider, (_, __) {});
    await Future.delayed(Duration.zero);
    expect(container.read(medicoHomeProvider).pendingCount, 0);
    expect(container.read(medicoHomeProvider).isLoading, isFalse);
  });
}
