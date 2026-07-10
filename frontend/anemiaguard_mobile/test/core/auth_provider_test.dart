import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:anemiaguard_mobile/core/auth/auth_provider.dart';
import 'package:anemiaguard_mobile/core/storage/auth_storage.dart';

class MockAuthStorage extends Mock implements AuthStorage {}

void main() {
  late MockAuthStorage storage;
  late ProviderContainer container;

  setUp(() {
    storage = MockAuthStorage();
    when(() => storage.getAccessToken()).thenAnswer((_) async => null);
    when(() => storage.getRole()).thenAnswer((_) async => null);
    when(() => storage.getUserId()).thenAnswer((_) async => null);
    when(() => storage.getDisplayName()).thenAnswer((_) async => null);

    container = ProviderContainer(
      overrides: [authStorageProvider.overrideWithValue(storage)],
    );
  });

  tearDown(() => container.dispose());

  test('starts unauthenticated after restore with no stored token', () async {
    await container.read(authProvider.notifier).restoreFuture;
    expect(container.read(authProvider).isAuthenticated, isFalse);
  });

  test('save() persists tokens and updates state', () async {
    when(() => storage.saveTokens(
      accessToken:  any(named: 'accessToken'),
      refreshToken: any(named: 'refreshToken'),
      role:         any(named: 'role'),
      userId:       any(named: 'userId'),
      displayName:  any(named: 'displayName'),
    )).thenAnswer((_) async {});

    await container.read(authProvider.notifier).save(
      accessToken:  'tok_abc',
      refreshToken: 'ref_xyz',
      role:         'PROMOTOR',
      userId:       'user-1',
      displayName:  'Test User',
    );

    final s = container.read(authProvider);
    expect(s.isAuthenticated, isTrue);
    expect(s.role, 'PROMOTOR');
    expect(s.userId, 'user-1');
  });

  test('logout() clears all state', () async {
    when(() => storage.saveTokens(
      accessToken:  any(named: 'accessToken'),
      refreshToken: any(named: 'refreshToken'),
      role:         any(named: 'role'),
      userId:       any(named: 'userId'),
      displayName:  any(named: 'displayName'),
    )).thenAnswer((_) async {});
    when(() => storage.clear()).thenAnswer((_) async {});

    await container.read(authProvider.notifier).save(
      accessToken:  'tok',
      refreshToken: 'ref',
      role:         'MEDICO',
      userId:       'u-2',
      displayName:  'Medico Test',
    );
    await container.read(authProvider.notifier).logout();

    expect(container.read(authProvider).isAuthenticated, isFalse);
    expect(container.read(authProvider).role, isNull);
  });

  test('restore() reads token from storage on init', () async {
    final storage2 = MockAuthStorage();
    when(() => storage2.getAccessToken()).thenAnswer((_) async => 'stored_tok');
    when(() => storage2.getRole()).thenAnswer((_) async => 'PROMOTOR');
    when(() => storage2.getUserId()).thenAnswer((_) async => 'u-3');
    when(() => storage2.getDisplayName()).thenAnswer((_) async => 'Ana García');

    final container2 = ProviderContainer(
      overrides: [authStorageProvider.overrideWithValue(storage2)],
    );
    addTearDown(container2.dispose);

    await container2.read(authProvider.notifier).restoreFuture;
    expect(container2.read(authProvider).isAuthenticated, isTrue);
    expect(container2.read(authProvider).role, 'PROMOTOR');
  });
}
