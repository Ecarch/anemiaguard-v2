import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:anemiaguard_mobile/core/auth/auth_provider.dart';
import 'package:anemiaguard_mobile/core/network/api_client.dart';
import 'package:anemiaguard_mobile/core/storage/auth_storage.dart';
import 'package:anemiaguard_mobile/features/auth/login/login_notifier.dart';

class MockApiClient   extends Mock implements ApiClient {}
class MockAuthStorage extends Mock implements AuthStorage {}

void main() {
  late MockApiClient   api;
  late MockAuthStorage storage;
  late ProviderContainer container;

  setUp(() {
    api     = MockApiClient();
    storage = MockAuthStorage();

    when(() => storage.getAccessToken()).thenAnswer((_) async => null);
    when(() => storage.getRole()).thenAnswer((_) async => null);
    when(() => storage.getUserId()).thenAnswer((_) async => null);
    when(() => storage.getDisplayName()).thenAnswer((_) async => null);

    container = ProviderContainer(overrides: [
      apiClientProvider.overrideWithValue(api),
      authStorageProvider.overrideWithValue(storage),
    ]);
  });

  tearDown(() => container.dispose());

  test('login success updates auth state', () async {
    when(() => api.login(
      email:    any(named: 'email'),
      password: any(named: 'password'),
    )).thenAnswer((_) async => {
      'accessToken':  'eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1LTEifQ.sig',
      'refreshToken': 'ref_xyz',
      'roles':        ['PROMOTOR'],
    });
    when(() => storage.saveTokens(
      accessToken:  any(named: 'accessToken'),
      refreshToken: any(named: 'refreshToken'),
      role:         any(named: 'role'),
      userId:       any(named: 'userId'),
      displayName:  any(named: 'displayName'),
    )).thenAnswer((_) async {});

    await container.read(loginProvider.notifier).login(
      email: 'user@test.com', password: '123456',
    );

    expect(container.read(loginProvider), isA<AsyncData<void>>());
    expect(container.read(authProvider).isAuthenticated, isTrue);
  });

  test('login empty fields returns error', () async {
    await container.read(loginProvider.notifier).login(
      email: '', password: '',
    );
    expect(container.read(loginProvider), isA<AsyncError>());
  });

  test('login 401 returns friendly error', () async {
    when(() => api.login(
      email:    any(named: 'email'),
      password: any(named: 'password'),
    )).thenThrow(Exception('401 Unauthorized'));

    await container.read(loginProvider.notifier).login(
      email: 'bad@test.com', password: 'wrong',
    );

    final state = container.read(loginProvider);
    expect(state, isA<AsyncError>());
    expect((state as AsyncError).error.toString(),
        contains('Correo o contraseña incorrectos'));
  });
}
