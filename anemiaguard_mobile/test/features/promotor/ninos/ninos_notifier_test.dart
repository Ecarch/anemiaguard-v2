import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:anemiaguard_mobile/core/network/api_client.dart';
import 'package:anemiaguard_mobile/features/promotor/ninos/ninos_notifier.dart';

class MockApiClient extends Mock implements ApiClient {}

final _fakeNinos = [
  {'id': '1', 'nombres': 'Ana',    'apellidos': 'García',  'zona': 'Lima Norte'},
  {'id': '2', 'nombres': 'Carlos', 'apellidos': 'Mendoza', 'zona': 'Lima Sur'},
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

  test('loads ninos on init', () async {
    when(() => api.getNinos()).thenAnswer((_) async => _fakeNinos);
    container.listen(ninosProvider, (_, __) {});
    await Future.delayed(Duration.zero);
    final state = container.read(ninosProvider);
    expect(state.isLoading, isFalse);
    expect(state.all.length, 2);
    expect(state.filtered.length, 2);
  });

  test('search filters by name', () async {
    when(() => api.getNinos()).thenAnswer((_) async => _fakeNinos);
    container.listen(ninosProvider, (_, __) {});
    await Future.delayed(Duration.zero);
    container.read(ninosProvider.notifier).search('ana');
    expect(container.read(ninosProvider).filtered.length, 1);
    expect(container.read(ninosProvider).filtered.first.nombres, 'Ana');
  });

  test('search by zona', () async {
    when(() => api.getNinos()).thenAnswer((_) async => _fakeNinos);
    container.listen(ninosProvider, (_, __) {});
    await Future.delayed(Duration.zero);
    container.read(ninosProvider.notifier).search('sur');
    expect(container.read(ninosProvider).filtered.length, 1);
    expect(container.read(ninosProvider).filtered.first.zona, 'Lima Sur');
  });

  test('empty search restores all', () async {
    when(() => api.getNinos()).thenAnswer((_) async => _fakeNinos);
    container.listen(ninosProvider, (_, __) {});
    await Future.delayed(Duration.zero);
    container.read(ninosProvider.notifier).search('ana');
    container.read(ninosProvider.notifier).search('');
    expect(container.read(ninosProvider).filtered.length, 2);
  });

  test('api failure sets error', () async {
    when(() => api.getNinos()).thenThrow(Exception('network error'));
    container.listen(ninosProvider, (_, __) {});
    await Future.delayed(Duration.zero);
    final state = container.read(ninosProvider);
    expect(state.isLoading, isFalse);
    expect(state.error, isNotNull);
  });
}
