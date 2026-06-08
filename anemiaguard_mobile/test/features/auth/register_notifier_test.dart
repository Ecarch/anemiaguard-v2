import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:anemiaguard_mobile/core/network/api_client.dart';
import 'package:anemiaguard_mobile/features/auth/register/register_notifier.dart';

class MockApiClient extends Mock implements ApiClient {}

void main() {
  late MockApiClient api;
  late ProviderContainer container;

  setUp(() {
    api = MockApiClient();
    container = ProviderContainer(
      overrides: [apiClientProvider.overrideWithValue(api)],
    );
  });
  tearDown(() => container.dispose());

  test('nextStep increments step', () {
    container.read(registerProvider.notifier).nextStep();
    expect(container.read(registerProvider).step, 1);
  });

  test('prevStep does not go below 0', () {
    container.read(registerProvider.notifier).prevStep();
    expect(container.read(registerProvider).step, 0);
  });

  test('submit calls api.register and returns email', () async {
    when(() => api.register(any())).thenAnswer((_) async {});
    container.read(registerProvider.notifier).updateForm(
      const RegisterForm(
        email: 'u@test.com', nombres: 'A', apellidos: 'B',
        password: '123456', zona: 'Lima Norte',
      ),
    );
    final email = await container.read(registerProvider.notifier).submit();
    expect(email, 'u@test.com');
  });

  test('submit on api failure returns null', () async {
    when(() => api.register(any())).thenThrow(Exception('server error'));
    final email = await container.read(registerProvider.notifier).submit();
    expect(email, isNull);
    expect(container.read(registerProvider).submitState, isA<AsyncError>());
  });
}
