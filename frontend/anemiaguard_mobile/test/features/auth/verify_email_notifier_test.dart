import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:anemiaguard_mobile/core/network/api_client.dart';
import 'package:anemiaguard_mobile/features/auth/verify_email/verify_email_notifier.dart';

class MockApiClient extends Mock implements ApiClient {}

void main() {
  late MockApiClient api;
  late ProviderContainer container;

  setUp(() {
    api = MockApiClient();
    container = ProviderContainer(
        overrides: [apiClientProvider.overrideWithValue(api)]);
  });
  tearDown(() => container.dispose());

  test('verify with 6-digit code succeeds', () async {
    when(() => api.verifyEmail(email: any(named: 'email'), code: any(named: 'code')))
        .thenAnswer((_) async {});
    await container.read(verifyEmailProvider.notifier)
        .verify(email: 'u@t.com', code: '123456');
    expect(container.read(verifyEmailProvider), isA<AsyncData<bool>>());
    expect((container.read(verifyEmailProvider) as AsyncData<bool>).value, isTrue);
  });

  test('verify with short code returns error without calling api', () async {
    await container.read(verifyEmailProvider.notifier)
        .verify(email: 'u@t.com', code: '123');
    expect(container.read(verifyEmailProvider), isA<AsyncError>());
  });

  test('verify with api 400 returns codigo incorrecto', () async {
    when(() => api.verifyEmail(email: any(named: 'email'), code: any(named: 'code')))
        .thenThrow(Exception('400 Bad Request'));
    await container.read(verifyEmailProvider.notifier)
        .verify(email: 'u@t.com', code: '999999');
    final state = container.read(verifyEmailProvider);
    expect(state, isA<AsyncError>());
    expect((state as AsyncError).error.toString(), contains('Código incorrecto'));
  });
}
