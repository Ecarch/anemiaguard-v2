# AnemiaguardV2 Mobile — Sprint 1: Foundation + Auth

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Proyecto Flutter funcional con navegación completa, tema, cliente HTTP con JWT, base de datos local (Drift) y flujo de autenticación completo (login, registro 3 pasos, OTP, olvidé contraseña).

**Architecture:** Clean layers — `core/` contiene tema, red, DB y auth storage; `features/auth/` contiene screens + notifiers; GoRouter con guard de sesión redirige automáticamente según token y rol. StateNotifier por pantalla, ProviderScope en la raíz.

**Tech Stack:** Flutter 3.x · Riverpod 2.5 · GoRouter 14 · Dio 5 · Drift 2.18 · flutter_secure_storage · permission_handler · mocktail (tests)

---

## Estructura de archivos (Sprint 1)

```
anemiaguard_mobile/
├── lib/
│   ├── main.dart                             ← ProviderScope + MaterialApp.router
│   ├── core/
│   │   ├── theme/
│   │   │   ├── app_colors.dart               ← ya existe, no tocar
│   │   │   ├── camera_theme.dart             ← ya existe, no tocar
│   │   │   └── app_theme.dart                ← ThemeData claro + oscuro
│   │   ├── router/
│   │   │   └── app_router.dart               ← GoRouter + redirect guard
│   │   ├── network/
│   │   │   ├── api_client.dart               ← Dio + BaseOptions
│   │   │   └── jwt_interceptor.dart          ← token inject + 401 refresh
│   │   ├── storage/
│   │   │   ├── app_database.dart             ← Drift DB + tabla local_visits
│   │   │   ├── visit_dao.dart                ← queries sobre local_visits
│   │   │   └── auth_storage.dart             ← flutter_secure_storage wrapper
│   │   └── auth/
│   │       ├── auth_state.dart               ← token, role, userId
│   │       └── auth_provider.dart            ← StateNotifier<AuthState>
│   └── features/
│       └── auth/
│           ├── login/
│           │   ├── login_screen.dart
│           │   └── login_notifier.dart
│           ├── register/
│           │   ├── register_screen.dart      ← Stepper 3 pasos en 1 Widget
│           │   └── register_notifier.dart
│           ├── verify_email/
│           │   ├── verify_email_screen.dart
│           │   └── verify_email_notifier.dart
│           └── forgot_password/
│               ├── forgot_password_screen.dart
│               └── forgot_password_notifier.dart
├── test/
│   ├── core/
│   │   └── auth_provider_test.dart
│   └── features/auth/
│       ├── login_notifier_test.dart
│       ├── register_notifier_test.dart
│       └── verify_email_notifier_test.dart
```

---

## Task 1: Scaffold del proyecto Flutter

**Files:**
- Create: `anemiaguard_mobile/` (scaffold completo con flutter create)
- Modify: `anemiaguard_mobile/pubspec.yaml`

- [ ] **Step 1: Scaffold**

```bash
cd "X:/JAVA 2026/anemaguard-v2/anemiaguard_mobile"
flutter create --project-name anemiaguard_mobile --org com.anemiaguard --platforms android,ios .
```

Esto genera `android/`, `ios/`, `test/`, `lib/main.dart` (será sobreescrito después).

- [ ] **Step 2: Reemplazar pubspec.yaml**

```yaml
name: anemiaguard_mobile
description: AnemiaguardV2 – App móvil para promotores y médicos de campo.
publish_to: 'none'
version: 1.0.0+1

environment:
  sdk: '>=3.3.0 <4.0.0'
  flutter: '>=3.19.0'

dependencies:
  flutter:
    sdk: flutter

  # Navegación
  go_router: ^14.2.0

  # Estado
  flutter_riverpod: ^2.5.1

  # HTTP
  dio: ^5.4.3+1

  # Auth storage
  flutter_secure_storage: ^9.2.2

  # DB local
  drift: ^2.18.0
  sqlite3_flutter_libs: ^0.5.24
  path_provider: ^2.1.3
  path: ^1.9.0

  # Conectividad
  connectivity_plus: ^6.0.3

  # Cámara + galería
  camera: ^0.11.0+2
  image_picker: ^1.1.2
  permission_handler: ^11.3.1

  # Serialización
  freezed_annotation: ^2.4.1
  json_annotation: ^4.9.0

  # Utilidades
  intl: ^0.19.0
  uuid: ^4.4.0

dev_dependencies:
  flutter_test:
    sdk: flutter
  flutter_lints: ^3.0.0
  build_runner: ^2.4.11
  drift_dev: ^2.18.0
  freezed: ^2.5.2
  json_serializable: ^6.8.0
  mocktail: ^1.0.4

flutter:
  uses-material-design: true
```

- [ ] **Step 3: Instalar dependencias**

```bash
flutter pub get
```

Esperado: `Got dependencies!` sin errores.

- [ ] **Step 4: Permisos Android**

Editar `android/app/src/main/AndroidManifest.xml`. Agregar dentro de `<manifest>`:

```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE"
    android:maxSdkVersion="32" />
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
<uses-permission android:name="android.permission.INTERNET" />
<uses-feature android:name="android.hardware.camera" android:required="false" />
```

- [ ] **Step 5: Permisos iOS**

Editar `ios/Runner/Info.plist`. Agregar dentro de `<dict>`:

```xml
<key>NSCameraUsageDescription</key>
<string>Se necesita la cámara para capturar la conjuntiva ocular.</string>
<key>NSPhotoLibraryUsageDescription</key>
<string>Para importar una imagen de la conjuntiva desde la galería.</string>
```

- [ ] **Step 6: Commit**

```bash
git add anemiaguard_mobile/
git commit -m "feat(mobile): scaffold Flutter project anemiaguard_mobile"
```

---

## Task 2: Core — Tema y colores

**Files:**
- Create: `anemiaguard_mobile/lib/core/theme/app_theme.dart`
- (app_colors.dart y camera_theme.dart ya existen)

- [ ] **Step 1: Crear app_theme.dart**

```dart
// lib/core/theme/app_theme.dart
import 'package:flutter/material.dart';
import 'app_colors.dart';

class AppTheme {
  const AppTheme._();

  static ThemeData get light => ThemeData(
    useMaterial3:     true,
    colorScheme:      ColorScheme.fromSeed(
      seedColor:      AppColors.primary,
      brightness:     Brightness.light,
    ),
    scaffoldBackgroundColor: AppColors.surfacePage,
    appBarTheme: const AppBarTheme(
      backgroundColor: AppColors.surfaceCard,
      foregroundColor: AppColors.textPrimary,
      elevation:       0,
      scrolledUnderElevation: 0,
      titleTextStyle:  TextStyle(
        color:      AppColors.textPrimary,
        fontSize:   17,
        fontWeight: FontWeight.w700,
        letterSpacing: -0.3,
      ),
    ),
    cardTheme: const CardThemeData(
      color:       AppColors.surfaceCard,
      elevation:   0,
      margin:      EdgeInsets.zero,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.all(Radius.circular(16)),
        side: BorderSide(color: AppColors.border),
      ),
    ),
    inputDecorationTheme: InputDecorationTheme(
      filled:      true,
      fillColor:   const Color(0xFFFAFBFF),
      border:      OutlineInputBorder(
        borderRadius: BorderRadius.circular(12),
        borderSide: const BorderSide(color: AppColors.border),
      ),
      enabledBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(12),
        borderSide: const BorderSide(color: AppColors.border),
      ),
      focusedBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(12),
        borderSide: const BorderSide(color: AppColors.primary, width: 1.5),
      ),
      contentPadding: const EdgeInsets.symmetric(horizontal: 14, vertical: 14),
    ),
    elevatedButtonTheme: ElevatedButtonThemeData(
      style: ElevatedButton.styleFrom(
        backgroundColor: AppColors.primary,
        foregroundColor: Colors.white,
        minimumSize:     const Size.fromHeight(48),
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(14),
        ),
        textStyle: const TextStyle(
          fontSize:    14,
          fontWeight:  FontWeight.w700,
          letterSpacing: 0.1,
        ),
      ),
    ),
  );
}
```

- [ ] **Step 2: Verificar que compila**

```bash
flutter analyze lib/core/theme/
```

Esperado: `No issues found!`

- [ ] **Step 3: Commit**

```bash
git add anemiaguard_mobile/lib/core/theme/app_theme.dart
git commit -m "feat(mobile): add AppTheme with Material3 light theme"
```

---

## Task 3: Core — Auth storage (flutter_secure_storage)

**Files:**
- Create: `anemiaguard_mobile/lib/core/storage/auth_storage.dart`
- Create: `anemiaguard_mobile/lib/core/auth/auth_state.dart`
- Create: `anemiaguard_mobile/lib/core/auth/auth_provider.dart`

- [ ] **Step 1: Crear auth_storage.dart**

```dart
// lib/core/storage/auth_storage.dart
import 'package:flutter_secure_storage/flutter_secure_storage.dart';

class AuthStorage {
  static const _kAccessToken  = 'access_token';
  static const _kRefreshToken = 'refresh_token';
  static const _kRole         = 'user_role';
  static const _kUserId       = 'user_id';

  final FlutterSecureStorage _s;
  const AuthStorage(this._s);

  Future<void> saveTokens({
    required String accessToken,
    required String refreshToken,
    required String role,
    required String userId,
  }) async {
    await Future.wait([
      _s.write(key: _kAccessToken,  value: accessToken),
      _s.write(key: _kRefreshToken, value: refreshToken),
      _s.write(key: _kRole,         value: role),
      _s.write(key: _kUserId,       value: userId),
    ]);
  }

  Future<String?> getAccessToken()  => _s.read(key: _kAccessToken);
  Future<String?> getRefreshToken() => _s.read(key: _kRefreshToken);
  Future<String?> getRole()         => _s.read(key: _kRole);
  Future<String?> getUserId()       => _s.read(key: _kUserId);

  Future<void> clear() => _s.deleteAll();
}

final authStorageProvider = Provider<AuthStorage>(
  (ref) => AuthStorage(const FlutterSecureStorage()),
);
```

- [ ] **Step 2: Crear auth_state.dart**

```dart
// lib/core/auth/auth_state.dart
class AuthState {
  final String? accessToken;
  final String? role;
  final String? userId;
  final bool    isLoading;

  const AuthState({
    this.accessToken,
    this.role,
    this.userId,
    this.isLoading = false,
  });

  bool get isAuthenticated => accessToken != null;

  AuthState copyWith({
    String? accessToken,
    String? role,
    String? userId,
    bool?   isLoading,
    bool    clearToken = false,
  }) => AuthState(
    accessToken: clearToken ? null : (accessToken ?? this.accessToken),
    role:        clearToken ? null : (role        ?? this.role),
    userId:      clearToken ? null : (userId      ?? this.userId),
    isLoading:   isLoading  ?? this.isLoading,
  );
}
```

- [ ] **Step 3: Crear auth_provider.dart**

```dart
// lib/core/auth/auth_provider.dart
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../storage/auth_storage.dart';
import 'auth_state.dart';

final authProvider = StateNotifierProvider<AuthNotifier, AuthState>(
  (ref) => AuthNotifier(ref.read(authStorageProvider)),
);

class AuthNotifier extends StateNotifier<AuthState> {
  final AuthStorage _storage;
  AuthNotifier(this._storage) : super(const AuthState()) {
    _restore();
  }

  Future<void> _restore() async {
    state = state.copyWith(isLoading: true);
    final token  = await _storage.getAccessToken();
    final role   = await _storage.getRole();
    final userId = await _storage.getUserId();
    state = AuthState(
      accessToken: token,
      role:        role,
      userId:      userId,
    );
  }

  Future<void> save({
    required String accessToken,
    required String refreshToken,
    required String role,
    required String userId,
  }) async {
    await _storage.saveTokens(
      accessToken:  accessToken,
      refreshToken: refreshToken,
      role:         role,
      userId:       userId,
    );
    state = state.copyWith(
      accessToken: accessToken,
      role:        role,
      userId:      userId,
    );
  }

  Future<void> logout() async {
    await _storage.clear();
    state = state.copyWith(clearToken: true);
  }
}
```

- [ ] **Step 4: Escribir test unitario**

Crear `test/core/auth_provider_test.dart`:

```dart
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

    container = ProviderContainer(
      overrides: [
        authStorageProvider.overrideWithValue(storage),
      ],
    );
  });

  tearDown(() => container.dispose());

  test('starts unauthenticated', () async {
    await Future.delayed(Duration.zero); // allow _restore()
    expect(container.read(authProvider).isAuthenticated, isFalse);
  });

  test('save() stores tokens in state', () async {
    when(() => storage.saveTokens(
      accessToken:  any(named: 'accessToken'),
      refreshToken: any(named: 'refreshToken'),
      role:         any(named: 'role'),
      userId:       any(named: 'userId'),
    )).thenAnswer((_) async {});

    await container.read(authProvider.notifier).save(
      accessToken:  'tok_abc',
      refreshToken: 'ref_xyz',
      role:         'PROMOTOR',
      userId:       'user-1',
    );

    final s = container.read(authProvider);
    expect(s.isAuthenticated, isTrue);
    expect(s.role, 'PROMOTOR');
  });

  test('logout() clears state', () async {
    when(() => storage.clear()).thenAnswer((_) async {});

    await container.read(authProvider.notifier).logout();
    expect(container.read(authProvider).isAuthenticated, isFalse);
  });
}
```

- [ ] **Step 5: Correr tests**

```bash
flutter test test/core/auth_provider_test.dart -v
```

Esperado: `All tests passed!`

- [ ] **Step 6: Commit**

```bash
git add anemiaguard_mobile/lib/core/storage/ anemiaguard_mobile/lib/core/auth/ anemiaguard_mobile/test/core/
git commit -m "feat(mobile): add AuthStorage + AuthNotifier + tests"
```

---

## Task 4: Core — Dio + JWT interceptor

**Files:**
- Create: `anemiaguard_mobile/lib/core/network/api_client.dart`
- Create: `anemiaguard_mobile/lib/core/network/jwt_interceptor.dart`

- [ ] **Step 1: Crear jwt_interceptor.dart**

```dart
// lib/core/network/jwt_interceptor.dart
import 'package:dio/dio.dart';
import '../storage/auth_storage.dart';

class JwtInterceptor extends Interceptor {
  final AuthStorage _storage;
  final Dio         _dio;
  bool  _refreshing = false;

  JwtInterceptor(this._storage, this._dio);

  @override
  Future<void> onRequest(
    RequestOptions options,
    RequestInterceptorHandler handler,
  ) async {
    final token = await _storage.getAccessToken();
    if (token != null) {
      options.headers['Authorization'] = 'Bearer $token';
    }
    handler.next(options);
  }

  @override
  Future<void> onError(
    DioException err,
    ErrorInterceptorHandler handler,
  ) async {
    if (err.response?.statusCode == 401 && !_refreshing) {
      _refreshing = true;
      try {
        final refresh = await _storage.getRefreshToken();
        if (refresh == null) {
          await _storage.clear();
          return handler.next(err);
        }
        final res = await _dio.post(
          '/auth/refresh',
          data: {'refreshToken': refresh},
          options: Options(extra: {'skipInterceptor': true}),
        );
        final newToken = res.data['accessToken'] as String;
        final newRefresh = res.data['refreshToken'] as String;
        final role   = await _storage.getRole()   ?? '';
        final userId = await _storage.getUserId() ?? '';
        await _storage.saveTokens(
          accessToken:  newToken,
          refreshToken: newRefresh,
          role:         role,
          userId:       userId,
        );
        // Reintentar la request original
        err.requestOptions.headers['Authorization'] = 'Bearer $newToken';
        final retried = await _dio.fetch(err.requestOptions);
        return handler.resolve(retried);
      } catch (_) {
        await _storage.clear();
      } finally {
        _refreshing = false;
      }
    }
    handler.next(err);
  }
}
```

- [ ] **Step 2: Crear api_client.dart**

```dart
// lib/core/network/api_client.dart
import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../storage/auth_storage.dart';
import 'jwt_interceptor.dart';

/// URL base para Android emulador: 10.0.2.2 apunta al localhost del host.
/// En dispositivo real o iOS: usa la IP de tu máquina en la red local.
const _kBaseUrl = 'http://10.0.2.2:9090/api/v1';

final apiClientProvider = Provider<ApiClient>((ref) {
  return ApiClient(ref.read(authStorageProvider));
});

class ApiClient {
  late final Dio dio;

  ApiClient(AuthStorage storage) {
    dio = Dio(BaseOptions(
      baseUrl:        _kBaseUrl,
      connectTimeout: const Duration(seconds: 10),
      receiveTimeout: const Duration(seconds: 15),
      headers:        {'Content-Type': 'application/json'},
    ));
    dio.interceptors.add(JwtInterceptor(storage, dio));
  }

  // ── Auth ─────────────────────────────────────────────────────────

  Future<Map<String, dynamic>> login({
    required String email,
    required String password,
  }) async {
    final res = await dio.post('/auth/login', data: {
      'email':    email,
      'password': password,
    });
    return res.data as Map<String, dynamic>;
  }

  Future<void> register(Map<String, dynamic> payload) =>
      dio.post('/auth/register', data: payload);

  Future<void> verifyEmail({
    required String email,
    required String code,
  }) =>
      dio.post('/auth/verify-email', data: {'email': email, 'code': code});

  Future<void> forgotPassword(String email) =>
      dio.post('/auth/forgot-password', data: {'email': email});

  // ── Niños ────────────────────────────────────────────────────────

  Future<List<dynamic>> getNinos() async {
    final res = await dio.get('/ninos');
    return res.data as List<dynamic>;
  }

  Future<Map<String, dynamic>> createNino(Map<String, dynamic> data) async {
    final res = await dio.post('/ninos', data: data);
    return res.data as Map<String, dynamic>;
  }

  // ── Visitas ──────────────────────────────────────────────────────

  Future<Map<String, dynamic>> createVisita(Map<String, dynamic> data) async {
    final res = await dio.post('/visitas', data: data);
    return res.data as Map<String, dynamic>;
  }

  Future<void> uploadImagen({
    required String visitaId,
    required String imagePath,
  }) async {
    final form = FormData.fromMap({
      'file': await MultipartFile.fromFile(imagePath, filename: 'conjuntiva.jpg'),
    });
    await dio.post('/visitas/$visitaId/imagen', data: form);
  }

  Future<Map<String, dynamic>> syncVisitas(List<Map<String, dynamic>> items) async {
    final res = await dio.post('/visitas/sync', data: {'items': items});
    return res.data as Map<String, dynamic>;
  }

  // ── Derivaciones ─────────────────────────────────────────────────

  Future<List<dynamic>> getDerivaciones({String status = 'PENDIENTE'}) async {
    final res = await dio.get('/derivaciones', queryParameters: {'status': status});
    return res.data as List<dynamic>;
  }

  Future<void> atenderDerivacion({
    required String id,
    required String centroSalud,
  }) =>
      dio.put('/derivaciones/$id/atender', data: {'centroSalud': centroSalud});
}
```

- [ ] **Step 3: Verificar**

```bash
flutter analyze lib/core/network/
```

Esperado: `No issues found!`

- [ ] **Step 4: Commit**

```bash
git add anemiaguard_mobile/lib/core/network/
git commit -m "feat(mobile): add Dio ApiClient + JWT interceptor with auto-refresh"
```

---

## Task 5: Core — Drift database (local_visits)

**Files:**
- Create: `anemiaguard_mobile/lib/core/storage/app_database.dart`
- Create: `anemiaguard_mobile/lib/core/storage/visit_dao.dart`

- [ ] **Step 1: Crear app_database.dart**

```dart
// lib/core/storage/app_database.dart
import 'dart:io';
import 'package:drift/drift.dart';
import 'package:drift/native.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';
import 'visit_dao.dart';

part 'app_database.g.dart';

// ── Tabla ────────────────────────────────────────────────────────────────────

class LocalVisits extends Table {
  TextColumn    get id         => text()();
  TextColumn    get syncUuid   => text().unique()();
  TextColumn    get ninoId     => text()();
  RealColumn    get peso        => real().nullable()();
  RealColumn    get talla       => real().nullable()();
  TextColumn    get imagePath   => text().nullable()();
  BoolColumn    get isSynced   => boolean().withDefault(const Constant(false))();
  DateTimeColumn get createdAt => dateTime()();

  @override
  Set<Column> get primaryKey => {id};
}

// ── Database ──────────────────────────────────────────────────────────────────

@DriftDatabase(tables: [LocalVisits], daos: [VisitDao])
class AppDatabase extends _$AppDatabase {
  AppDatabase() : super(_openConnection());

  @override
  int get schemaVersion => 1;
}

LazyDatabase _openConnection() {
  return LazyDatabase(() async {
    final dir  = await getApplicationDocumentsDirectory();
    final file = File(p.join(dir.path, 'anemiaguard.db'));
    return NativeDatabase.createInBackground(file);
  });
}

final dbProvider = Provider<AppDatabase>((ref) => AppDatabase());
```

- [ ] **Step 2: Crear visit_dao.dart**

```dart
// lib/core/storage/visit_dao.dart
import 'package:drift/drift.dart';
import 'app_database.dart';

part 'visit_dao.g.dart';

@DriftAccessor(tables: [LocalVisits])
class VisitDao extends DatabaseAccessor<AppDatabase> with _$VisitDaoMixin {
  VisitDao(super.db);

  Future<List<LocalVisit>> findUnsyncedVisits() =>
      (select(localVisits)..where((t) => t.isSynced.equals(false))).get();

  Future<List<LocalVisit>> findAll() => select(localVisits).get();

  Future<void> upsert(LocalVisitsCompanion entry) =>
      into(localVisits).insertOnConflictUpdate(entry);

  Future<void> markSynced(String id) =>
      (update(localVisits)..where((t) => t.id.equals(id)))
          .write(const LocalVisitsCompanion(isSynced: Value(true)));

  Future<int> countUnsynced() async {
    final rows = await findUnsyncedVisits();
    return rows.length;
  }
}
```

- [ ] **Step 3: Generar código de Drift**

```bash
cd anemiaguard_mobile
dart run build_runner build --delete-conflicting-outputs
```

Esperado: genera `app_database.g.dart` y `visit_dao.g.dart` en `lib/core/storage/`.

- [ ] **Step 4: Verificar**

```bash
flutter analyze lib/core/storage/
```

Esperado: `No issues found!`

- [ ] **Step 5: Commit**

```bash
git add anemiaguard_mobile/lib/core/storage/ anemiaguard_mobile/lib/core/auth/
git commit -m "feat(mobile): add Drift DB schema (local_visits) + VisitDao"
```

---

## Task 6: Core — GoRouter con guard de sesión

**Files:**
- Create: `anemiaguard_mobile/lib/core/router/app_router.dart`
- Modify: `anemiaguard_mobile/lib/main.dart`

- [ ] **Step 1: Crear app_router.dart**

```dart
// lib/core/router/app_router.dart
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../core/auth/auth_provider.dart';
import '../../features/auth/login/login_screen.dart';
import '../../features/auth/register/register_screen.dart';
import '../../features/auth/verify_email/verify_email_screen.dart';
import '../../features/auth/forgot_password/forgot_password_screen.dart';
// Sprint 2 — descomentar cuando existan:
// import '../../features/home/promotor_home_screen.dart';
// import '../../features/home/medico_home_screen.dart';

final routerProvider = Provider<GoRouter>((ref) {
  final authNotifier = ref.read(authProvider.notifier);

  return GoRouter(
    initialLocation: '/login',
    refreshListenable: _AuthListenable(ref),
    redirect: (context, state) {
      // Esperar a que se restaure el token del storage
      final auth = ref.read(authProvider);
      if (auth.isLoading) return null;

      final loggedIn  = auth.isAuthenticated;
      final authRoutes = ['/login', '/register', '/verify-email', '/forgot-password'];
      final onAuthRoute = authRoutes.any((r) => state.matchedLocation.startsWith(r));

      if (!loggedIn && !onAuthRoute) return '/login';
      if (loggedIn && onAuthRoute) {
        return auth.role == 'MEDICO' ? '/medico/home' : '/home';
      }
      return null;
    },
    routes: [
      GoRoute(
        path:    '/login',
        builder: (_, __) => const LoginScreen(),
      ),
      GoRoute(
        path:    '/register',
        builder: (_, __) => const RegisterScreen(),
      ),
      GoRoute(
        path:    '/verify-email',
        builder: (context, state) {
          final email = state.extra as String? ?? '';
          return VerifyEmailScreen(email: email);
        },
      ),
      GoRoute(
        path:    '/forgot-password',
        builder: (_, __) => const ForgotPasswordScreen(),
      ),
      // Placeholders hasta Sprint 2
      GoRoute(
        path:    '/home',
        builder: (_, __) => const _PlaceholderScreen(title: 'Home PROMOTOR'),
      ),
      GoRoute(
        path:    '/medico/home',
        builder: (_, __) => const _PlaceholderScreen(title: 'Home MÉDICO'),
      ),
    ],
  );
});

class _AuthListenable extends ChangeNotifier {
  _AuthListenable(ProviderRef ref) {
    ref.listen<AuthState>(authProvider, (_, __) => notifyListeners());
  }
}

class _PlaceholderScreen extends StatelessWidget {
  final String title;
  const _PlaceholderScreen({required this.title});

  @override
  Widget build(BuildContext context) => Scaffold(
    body: Center(child: Text(title, style: const TextStyle(fontSize: 24))),
  );
}
```

- [ ] **Step 2: Actualizar main.dart**

```dart
// lib/main.dart
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'core/router/app_router.dart';
import 'core/theme/app_theme.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const ProviderScope(child: AnemiaguardApp()));
}

class AnemiaguardApp extends ConsumerWidget {
  const AnemiaguardApp({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final router = ref.watch(routerProvider);
    return MaterialApp.router(
      title:              'AnemiaguardV2',
      debugShowCheckedModeBanner: false,
      theme:              AppTheme.light,
      routerConfig:       router,
    );
  }
}
```

- [ ] **Step 3: Smoke test — compila y lanza login**

```bash
flutter run
```

Esperado: pantalla de Login (aunque vacía por ahora). No hay errores de compilación.

- [ ] **Step 4: Commit**

```bash
git add anemiaguard_mobile/lib/core/router/ anemiaguard_mobile/lib/main.dart
git commit -m "feat(mobile): add GoRouter with auth guard + placeholder home screens"
```

---

## Task 7: Auth — LoginScreen + LoginNotifier

**Files:**
- Create: `anemiaguard_mobile/lib/features/auth/login/login_notifier.dart`
- Create: `anemiaguard_mobile/lib/features/auth/login/login_screen.dart`
- Create: `anemiaguard_mobile/test/features/auth/login_notifier_test.dart`

- [ ] **Step 1: Crear login_notifier.dart**

```dart
// lib/features/auth/login/login_notifier.dart
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/auth/auth_provider.dart';
import '../../../core/network/api_client.dart';

final loginProvider =
    StateNotifierProvider.autoDispose<LoginNotifier, AsyncValue<void>>(
  (ref) => LoginNotifier(
    ref.read(apiClientProvider),
    ref.read(authProvider.notifier),
  ),
);

class LoginNotifier extends StateNotifier<AsyncValue<void>> {
  final ApiClient    _api;
  final AuthNotifier _auth;

  LoginNotifier(this._api, this._auth) : super(const AsyncData(null));

  Future<void> login({
    required String email,
    required String password,
  }) async {
    if (email.isEmpty || password.isEmpty) {
      state = AsyncError('Completa todos los campos', StackTrace.current);
      return;
    }

    state = const AsyncLoading();
    try {
      final data = await _api.login(email: email, password: password);
      await _auth.save(
        accessToken:  data['accessToken']  as String,
        refreshToken: data['refreshToken'] as String,
        role:         data['role']         as String,
        userId:       data['userId']       as String,
      );
      state = const AsyncData(null);
    } catch (e, st) {
      state = AsyncError(_friendlyError(e), st);
    }
  }

  String _friendlyError(Object e) {
    final msg = e.toString().toLowerCase();
    if (msg.contains('401') || msg.contains('credenciales') || msg.contains('invalid')) {
      return 'Correo o contraseña incorrectos';
    }
    if (msg.contains('connection') || msg.contains('socket')) {
      return 'Sin conexión. Verifica tu red.';
    }
    return 'Error al iniciar sesión. Intenta de nuevo.';
  }
}
```

- [ ] **Step 2: Escribir test**

```dart
// test/features/auth/login_notifier_test.dart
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
      'accessToken':  'tok_123',
      'refreshToken': 'ref_xyz',
      'role':         'PROMOTOR',
      'userId':       'u-1',
    });
    when(() => storage.saveTokens(
      accessToken:  any(named: 'accessToken'),
      refreshToken: any(named: 'refreshToken'),
      role:         any(named: 'role'),
      userId:       any(named: 'userId'),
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
```

- [ ] **Step 3: Correr tests**

```bash
flutter test test/features/auth/login_notifier_test.dart -v
```

Esperado: `All tests passed!`

- [ ] **Step 4: Crear login_screen.dart**

```dart
// lib/features/auth/login/login_screen.dart
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../../core/theme/app_colors.dart';
import 'login_notifier.dart';

class LoginScreen extends ConsumerStatefulWidget {
  const LoginScreen({super.key});

  @override
  ConsumerState<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends ConsumerState<LoginScreen> {
  final _emailCtrl    = TextEditingController();
  final _passwordCtrl = TextEditingController();
  bool  _showPassword = false;

  @override
  void dispose() {
    _emailCtrl.dispose();
    _passwordCtrl.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    await ref.read(loginProvider.notifier).login(
      email:    _emailCtrl.text.trim(),
      password: _passwordCtrl.text,
    );
  }

  @override
  Widget build(BuildContext context) {
    final state = ref.watch(loginProvider);
    final isLoading = state is AsyncLoading;

    ref.listen<AsyncValue<void>>(loginProvider, (_, next) {
      if (next is AsyncError) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content:         Text(next.error.toString()),
            backgroundColor: const Color(0xFFEF4444),
          ),
        );
      }
    });

    return Scaffold(
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.symmetric(horizontal: 28, vertical: 32),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const SizedBox(height: 32),
              // Logo + marca
              Container(
                width: 58, height: 58,
                decoration: BoxDecoration(
                  gradient: const LinearGradient(
                    begin: Alignment.topLeft,
                    end:   Alignment.bottomRight,
                    colors: [AppColors.primary, AppColors.accent],
                  ),
                  borderRadius: BorderRadius.circular(20),
                  boxShadow: [
                    BoxShadow(
                      color:      AppColors.primary.withOpacity(0.30),
                      blurRadius: 20,
                      offset:     const Offset(0, 8),
                    ),
                  ],
                ),
                child: const Icon(Icons.health_and_safety, color: Colors.white, size: 28),
              ),
              const SizedBox(height: 20),
              const Text(
                'Bienvenido',
                style: TextStyle(
                  fontSize:    28,
                  fontWeight:  FontWeight.w800,
                  color:       AppColors.textPrimary,
                  letterSpacing: -0.5,
                ),
              ),
              const SizedBox(height: 4),
              const Text(
                'Ingresa con tu cuenta institucional',
                style: TextStyle(fontSize: 14, color: AppColors.textSecondary),
              ),
              const SizedBox(height: 36),

              // Email
              const Text('Correo institucional',
                  style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600,
                      color: AppColors.textPrimary)),
              const SizedBox(height: 6),
              TextField(
                controller:   _emailCtrl,
                keyboardType: TextInputType.emailAddress,
                autocorrect:  false,
                decoration:   const InputDecoration(hintText: 'usuario@desco.org'),
              ),
              const SizedBox(height: 16),

              // Contraseña
              const Text('Contraseña',
                  style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600,
                      color: AppColors.textPrimary)),
              const SizedBox(height: 6),
              TextField(
                controller:   _passwordCtrl,
                obscureText:  !_showPassword,
                decoration: InputDecoration(
                  hintText: '••••••••',
                  suffixIcon: IconButton(
                    icon: Icon(
                      _showPassword ? Icons.visibility_off : Icons.visibility,
                      color: AppColors.textMuted,
                    ),
                    onPressed: () => setState(() => _showPassword = !_showPassword),
                  ),
                ),
              ),
              const SizedBox(height: 8),

              // Olvidé contraseña
              Align(
                alignment: Alignment.centerRight,
                child: TextButton(
                  onPressed: () => context.push('/forgot-password'),
                  child: const Text('¿Olvidaste tu contraseña?',
                      style: TextStyle(color: AppColors.primary, fontSize: 13)),
                ),
              ),
              const SizedBox(height: 20),

              // Botón ingresar
              ElevatedButton(
                onPressed: isLoading ? null : _submit,
                child: isLoading
                    ? const SizedBox(
                        width: 22, height: 22,
                        child: CircularProgressIndicator(
                            strokeWidth: 2.5, color: Colors.white),
                      )
                    : const Text('Ingresar al sistema'),
              ),
              const SizedBox(height: 16),

              // Crear cuenta
              Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  const Text('¿Eres nuevo?',
                      style: TextStyle(color: AppColors.textSecondary, fontSize: 13)),
                  TextButton(
                    onPressed: () => context.push('/register'),
                    child: const Text('Crear cuenta',
                        style: TextStyle(
                            color: AppColors.primary, fontWeight: FontWeight.w700,
                            fontSize: 13)),
                  ),
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }
}
```

- [ ] **Step 5: Verificar visualmente**

```bash
flutter run
```

Esperado: pantalla de login con logo, campos email/password, botón "Ingresar al sistema".

- [ ] **Step 6: Commit**

```bash
git add anemiaguard_mobile/lib/features/auth/login/ anemiaguard_mobile/test/features/auth/login_notifier_test.dart
git commit -m "feat(mobile): add LoginScreen + LoginNotifier + tests"
```

---

## Task 8: Auth — RegisterScreen (3 pasos) + RegisterNotifier

**Files:**
- Create: `anemiaguard_mobile/lib/features/auth/register/register_notifier.dart`
- Create: `anemiaguard_mobile/lib/features/auth/register/register_screen.dart`
- Create: `anemiaguard_mobile/test/features/auth/register_notifier_test.dart`

- [ ] **Step 1: Crear register_notifier.dart**

```dart
// lib/features/auth/register/register_notifier.dart
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/network/api_client.dart';

class RegisterForm {
  final String nombres;
  final String apellidos;
  final String email;
  final String password;
  final String zona;
  final String role;
  final bool   consentimiento;

  const RegisterForm({
    this.nombres       = '',
    this.apellidos     = '',
    this.email         = '',
    this.password      = '',
    this.zona          = '',
    this.role          = 'PROMOTOR',
    this.consentimiento = false,
  });

  RegisterForm copyWith({
    String? nombres, String? apellidos, String? email,
    String? password, String? zona, String? role, bool? consentimiento,
  }) => RegisterForm(
    nombres:        nombres        ?? this.nombres,
    apellidos:      apellidos      ?? this.apellidos,
    email:          email          ?? this.email,
    password:       password       ?? this.password,
    zona:           zona           ?? this.zona,
    role:           role           ?? this.role,
    consentimiento: consentimiento ?? this.consentimiento,
  );

  Map<String, dynamic> toJson() => {
    'firstName': nombres,
    'lastName':  apellidos,
    'email':     email,
    'password':  password,
    'zona':      zona,
    'role':      role,
  };
}

class RegisterState {
  final int              step;
  final RegisterForm     form;
  final AsyncValue<void> submitState;

  const RegisterState({
    this.step        = 0,
    this.form        = const RegisterForm(),
    this.submitState = const AsyncData(null),
  });

  RegisterState copyWith({
    int? step, RegisterForm? form, AsyncValue<void>? submitState,
  }) => RegisterState(
    step:        step        ?? this.step,
    form:        form        ?? this.form,
    submitState: submitState ?? this.submitState,
  );
}

final registerProvider =
    StateNotifierProvider.autoDispose<RegisterNotifier, RegisterState>(
  (ref) => RegisterNotifier(ref.read(apiClientProvider)),
);

class RegisterNotifier extends StateNotifier<RegisterState> {
  final ApiClient _api;
  RegisterNotifier(this._api) : super(const RegisterState());

  void updateForm(RegisterForm form) => state = state.copyWith(form: form);

  void nextStep() {
    if (state.step < 2) state = state.copyWith(step: state.step + 1);
  }

  void prevStep() {
    if (state.step > 0) state = state.copyWith(step: state.step - 1);
  }

  Future<String?> submit() async {
    state = state.copyWith(submitState: const AsyncLoading());
    try {
      await _api.register(state.form.toJson());
      state = state.copyWith(submitState: const AsyncData(null));
      return state.form.email;
    } catch (e, st) {
      state = state.copyWith(submitState: AsyncError(e, st));
      return null;
    }
  }
}
```

- [ ] **Step 2: Escribir tests**

```dart
// test/features/auth/register_notifier_test.dart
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
      const RegisterForm(email: 'u@test.com', nombres: 'A', apellidos: 'B',
          password: '123456', zona: 'Lima Norte'),
    );
    final email = await container.read(registerProvider.notifier).submit();
    expect(email, 'u@test.com');
  });
}
```

- [ ] **Step 3: Correr tests**

```bash
flutter test test/features/auth/register_notifier_test.dart -v
```

Esperado: `All tests passed!`

- [ ] **Step 4: Crear register_screen.dart**

```dart
// lib/features/auth/register/register_screen.dart
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../../core/theme/app_colors.dart';
import 'register_notifier.dart';

class RegisterScreen extends ConsumerWidget {
  const RegisterScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(registerProvider);

    return Scaffold(
      appBar: AppBar(
        title: const Text('Nueva cuenta'),
        leading: state.step == 0
            ? BackButton(onPressed: () => context.pop())
            : BackButton(
                onPressed: () =>
                    ref.read(registerProvider.notifier).prevStep()),
      ),
      body: Column(
        children: [
          _StepIndicator(currentStep: state.step),
          Expanded(
            child: AnimatedSwitcher(
              duration: const Duration(milliseconds: 220),
              child: switch (state.step) {
                0 => _Step1(key: const ValueKey(0)),
                1 => _Step2(key: const ValueKey(1)),
                _ => _Step3(key: const ValueKey(2)),
              },
            ),
          ),
        ],
      ),
    );
  }
}

// ── Stepper visual ──────────────────────────────────────────────────────────

class _StepIndicator extends StatelessWidget {
  final int currentStep;
  const _StepIndicator({required this.currentStep});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 28, vertical: 14),
      child: Row(
        children: List.generate(5, (i) {
          if (i.isOdd) {
            // Línea conectora
            final filled = currentStep > i ~/ 2;
            return Expanded(
              child: Container(
                height: 2,
                color: filled ? AppColors.clinical : AppColors.border,
              ),
            );
          }
          final stepIdx = i ~/ 2;
          final done    = currentStep > stepIdx;
          final active  = currentStep == stepIdx;
          return Container(
            width: 28, height: 28,
            decoration: BoxDecoration(
              shape: BoxShape.circle,
              color: done    ? AppColors.clinical
                   : active  ? AppColors.primary
                   : AppColors.border,
            ),
            child: Center(
              child: done
                  ? const Icon(Icons.check, size: 14, color: Colors.white)
                  : Text(
                      '${stepIdx + 1}',
                      style: TextStyle(
                        fontSize:   12,
                        fontWeight: FontWeight.w700,
                        color:      active ? Colors.white : AppColors.textMuted,
                      ),
                    ),
            ),
          );
        }),
      ),
    );
  }
}

// ── Paso 1: Datos personales ─────────────────────────────────────────────────

class _Step1 extends ConsumerStatefulWidget {
  const _Step1({super.key});

  @override
  ConsumerState<_Step1> createState() => _Step1State();
}

class _Step1State extends ConsumerState<_Step1> {
  late final TextEditingController _nombres;
  late final TextEditingController _apellidos;
  late final TextEditingController _zona;

  @override
  void initState() {
    super.initState();
    final form = ref.read(registerProvider).form;
    _nombres   = TextEditingController(text: form.nombres);
    _apellidos = TextEditingController(text: form.apellidos);
    _zona      = TextEditingController(text: form.zona);
  }

  @override
  void dispose() {
    _nombres.dispose(); _apellidos.dispose(); _zona.dispose();
    super.dispose();
  }

  void _next() {
    if (_nombres.text.isEmpty || _apellidos.text.isEmpty || _zona.text.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Completa todos los campos')),
      );
      return;
    }
    ref.read(registerProvider.notifier).updateForm(
      ref.read(registerProvider).form.copyWith(
        nombres:   _nombres.text.trim(),
        apellidos: _apellidos.text.trim(),
        zona:      _zona.text.trim(),
      ),
    );
    ref.read(registerProvider.notifier).nextStep();
  }

  @override
  Widget build(BuildContext context) {
    return SingleChildScrollView(
      padding: const EdgeInsets.symmetric(horizontal: 28, vertical: 8),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text('Paso 1 de 3 · Datos personales',
              style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600,
                  color: AppColors.primary)),
          const SizedBox(height: 20),
          _Field(label: 'Nombre(s)', controller: _nombres,
              hint: 'Eduardo'),
          const SizedBox(height: 14),
          _Field(label: 'Apellidos', controller: _apellidos,
              hint: 'Carrión López'),
          const SizedBox(height: 14),
          _Field(label: 'Zona o establecimiento', controller: _zona,
              hint: 'Lima Norte'),
          const SizedBox(height: 28),
          ElevatedButton(
            onPressed: _next,
            child: const Text('Continuar →'),
          ),
        ],
      ),
    );
  }
}

// ── Paso 2: Credenciales ─────────────────────────────────────────────────────

class _Step2 extends ConsumerStatefulWidget {
  const _Step2({super.key});

  @override
  ConsumerState<_Step2> createState() => _Step2State();
}

class _Step2State extends ConsumerState<_Step2> {
  late final TextEditingController _email;
  late final TextEditingController _password;
  bool _showPwd = false;

  @override
  void initState() {
    super.initState();
    final form = ref.read(registerProvider).form;
    _email    = TextEditingController(text: form.email);
    _password = TextEditingController(text: form.password);
  }

  @override
  void dispose() {
    _email.dispose(); _password.dispose();
    super.dispose();
  }

  void _next() {
    final emailRx = RegExp(r'^[\w\.-]+@[\w\.-]+\.\w+$');
    if (!emailRx.hasMatch(_email.text)) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Correo no válido')),
      );
      return;
    }
    if (_password.text.length < 6) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Mínimo 6 caracteres')),
      );
      return;
    }
    ref.read(registerProvider.notifier).updateForm(
      ref.read(registerProvider).form.copyWith(
        email:    _email.text.trim(),
        password: _password.text,
      ),
    );
    ref.read(registerProvider.notifier).nextStep();
  }

  @override
  Widget build(BuildContext context) {
    return SingleChildScrollView(
      padding: const EdgeInsets.symmetric(horizontal: 28, vertical: 8),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text('Paso 2 de 3 · Credenciales',
              style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600,
                  color: AppColors.primary)),
          const SizedBox(height: 20),
          _Field(label: 'Correo institucional', controller: _email,
              hint: 'usuario@desco.org',
              keyboard: TextInputType.emailAddress),
          const SizedBox(height: 14),
          Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Text('Contraseña',
                  style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600,
                      color: AppColors.textPrimary)),
              const SizedBox(height: 6),
              TextField(
                controller:  _password,
                obscureText: !_showPwd,
                decoration:  InputDecoration(
                  hintText: 'Mínimo 6 caracteres',
                  suffixIcon: IconButton(
                    icon: Icon(_showPwd ? Icons.visibility_off : Icons.visibility,
                        color: AppColors.textMuted),
                    onPressed: () => setState(() => _showPwd = !_showPwd),
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 28),
          ElevatedButton(onPressed: _next, child: const Text('Continuar →')),
        ],
      ),
    );
  }
}

// ── Paso 3: Rol + consentimiento + confirmar ─────────────────────────────────

class _Step3 extends ConsumerWidget {
  const _Step3({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state   = ref.watch(registerProvider);
    final form    = state.form;
    final loading = state.submitState is AsyncLoading;

    Future<void> submit() async {
      if (!form.consentimiento) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Acepta el consentimiento para continuar')),
        );
        return;
      }
      final email = await ref.read(registerProvider.notifier).submit();
      if (email != null && context.mounted) {
        context.pushReplacement('/verify-email', extra: email);
      } else if (state.submitState is AsyncError && context.mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(
              (state.submitState as AsyncError).error.toString()),
            backgroundColor: const Color(0xFFEF4444),
          ),
        );
      }
    }

    return SingleChildScrollView(
      padding: const EdgeInsets.symmetric(horizontal: 28, vertical: 8),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text('Paso 3 de 3 · Confirmar',
              style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600,
                  color: AppColors.primary)),
          const SizedBox(height: 20),
          // Rol
          const Text('Rol en el programa',
              style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600,
                  color: AppColors.textPrimary)),
          const SizedBox(height: 8),
          Row(
            children: ['PROMOTOR', 'MEDICO'].map((r) {
              final selected = form.role == r;
              return Padding(
                padding: const EdgeInsets.only(right: 10),
                child: GestureDetector(
                  onTap: () => ref.read(registerProvider.notifier).updateForm(
                    form.copyWith(role: r),
                  ),
                  child: Container(
                    padding: const EdgeInsets.symmetric(
                        horizontal: 18, vertical: 10),
                    decoration: BoxDecoration(
                      color:        selected ? AppColors.primaryLight : AppColors.surfacePage,
                      borderRadius: BorderRadius.circular(10),
                      border:       Border.all(
                        color: selected ? AppColors.primary : AppColors.border,
                        width: selected ? 1.5 : 1,
                      ),
                    ),
                    child: Text(r,
                        style: TextStyle(
                          fontSize:   13,
                          fontWeight: FontWeight.w700,
                          color:      selected ? AppColors.primary : AppColors.textSecondary,
                        )),
                  ),
                ),
              );
            }).toList(),
          ),
          const SizedBox(height: 20),
          // Consentimiento
          GestureDetector(
            onTap: () => ref.read(registerProvider.notifier).updateForm(
              form.copyWith(consentimiento: !form.consentimiento),
            ),
            child: Container(
              padding: const EdgeInsets.all(14),
              decoration: BoxDecoration(
                color:        form.consentimiento
                    ? const Color(0xFFF0FDF4)
                    : AppColors.surfacePage,
                borderRadius: BorderRadius.circular(12),
                border:       Border.all(
                  color: form.consentimiento
                      ? const Color(0xFF10B981)
                      : AppColors.border,
                ),
              ),
              child: Row(
                children: [
                  Icon(
                    form.consentimiento
                        ? Icons.check_box
                        : Icons.check_box_outline_blank,
                    color: form.consentimiento
                        ? const Color(0xFF10B981)
                        : AppColors.textMuted,
                  ),
                  const SizedBox(width: 10),
                  const Expanded(
                    child: Text(
                      'Acepto los términos de uso y el tratamiento de datos personales.',
                      style: TextStyle(fontSize: 12, color: AppColors.textSecondary,
                          height: 1.5),
                    ),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 28),
          ElevatedButton(
            onPressed: loading ? null : submit,
            child: loading
                ? const SizedBox(
                    width: 22, height: 22,
                    child: CircularProgressIndicator(
                        strokeWidth: 2.5, color: Colors.white))
                : const Text('Crear cuenta'),
          ),
        ],
      ),
    );
  }
}

// ── Widget helper ─────────────────────────────────────────────────────────────

class _Field extends StatelessWidget {
  final String              label;
  final TextEditingController controller;
  final String              hint;
  final TextInputType       keyboard;

  const _Field({
    required this.label,
    required this.controller,
    required this.hint,
    this.keyboard = TextInputType.text,
  });

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(label,
            style: const TextStyle(fontSize: 13, fontWeight: FontWeight.w600,
                color: AppColors.textPrimary)),
        const SizedBox(height: 6),
        TextField(
          controller:   controller,
          keyboardType: keyboard,
          decoration:   InputDecoration(hintText: hint),
        ),
      ],
    );
  }
}
```

- [ ] **Step 5: Verificar**

```bash
flutter analyze lib/features/auth/register/
flutter test test/features/auth/register_notifier_test.dart -v
```

Esperado: sin errores, tests pasan.

- [ ] **Step 6: Commit**

```bash
git add anemiaguard_mobile/lib/features/auth/register/ anemiaguard_mobile/test/features/auth/register_notifier_test.dart
git commit -m "feat(mobile): add RegisterScreen (3 steps) + RegisterNotifier + tests"
```

---

## Task 9: Auth — VerifyEmailScreen (OTP) + Notifier

**Files:**
- Create: `anemiaguard_mobile/lib/features/auth/verify_email/verify_email_notifier.dart`
- Create: `anemiaguard_mobile/lib/features/auth/verify_email/verify_email_screen.dart`
- Create: `anemiaguard_mobile/test/features/auth/verify_email_notifier_test.dart`

- [ ] **Step 1: Crear verify_email_notifier.dart**

```dart
// lib/features/auth/verify_email/verify_email_notifier.dart
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/network/api_client.dart';

final verifyEmailProvider =
    StateNotifierProvider.autoDispose<VerifyEmailNotifier, AsyncValue<bool>>(
  (ref) => VerifyEmailNotifier(ref.read(apiClientProvider)),
);

class VerifyEmailNotifier extends StateNotifier<AsyncValue<bool>> {
  final ApiClient _api;
  VerifyEmailNotifier(this._api) : super(const AsyncData(false));

  Future<void> verify({required String email, required String code}) async {
    if (code.length != 6) {
      state = AsyncError('Ingresa los 6 dígitos', StackTrace.current);
      return;
    }
    state = const AsyncLoading();
    try {
      await _api.verifyEmail(email: email, code: code);
      state = const AsyncData(true); // true = verificado exitosamente
    } catch (e, st) {
      state = AsyncError(
          e.toString().contains('400') ? 'Código incorrecto' : 'Error al verificar', st);
    }
  }
}
```

- [ ] **Step 2: Escribir test**

```dart
// test/features/auth/verify_email_notifier_test.dart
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

  test('verify with short code returns error', () async {
    await container.read(verifyEmailProvider.notifier)
        .verify(email: 'u@t.com', code: '123');
    expect(container.read(verifyEmailProvider), isA<AsyncError>());
  });
}
```

- [ ] **Step 3: Correr tests**

```bash
flutter test test/features/auth/verify_email_notifier_test.dart -v
```

- [ ] **Step 4: Crear verify_email_screen.dart**

```dart
// lib/features/auth/verify_email/verify_email_screen.dart
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../../core/theme/app_colors.dart';
import 'verify_email_notifier.dart';

class VerifyEmailScreen extends ConsumerStatefulWidget {
  final String email;
  const VerifyEmailScreen({super.key, required this.email});

  @override
  ConsumerState<VerifyEmailScreen> createState() => _VerifyEmailScreenState();
}

class _VerifyEmailScreenState extends ConsumerState<VerifyEmailScreen> {
  final List<TextEditingController> _ctrls =
      List.generate(6, (_) => TextEditingController());
  final List<FocusNode> _nodes = List.generate(6, (_) => FocusNode());

  String get _code => _ctrls.map((c) => c.text).join();

  @override
  void dispose() {
    for (final c in _ctrls) c.dispose();
    for (final n in _nodes) n.dispose();
    super.dispose();
  }

  void _onDigit(int index, String value) {
    if (value.length > 1) return;
    if (value.isNotEmpty && index < 5) {
      _nodes[index + 1].requestFocus();
    }
    setState(() {});
  }

  void _onBackspace(int index) {
    if (_ctrls[index].text.isEmpty && index > 0) {
      _nodes[index - 1].requestFocus();
      _ctrls[index - 1].clear();
    }
    setState(() {});
  }

  Future<void> _submit() async {
    await ref.read(verifyEmailProvider.notifier).verify(
      email: widget.email,
      code:  _code,
    );
  }

  @override
  Widget build(BuildContext context) {
    final state     = ref.watch(verifyEmailProvider);
    final isLoading = state is AsyncLoading;

    ref.listen<AsyncValue<bool>>(verifyEmailProvider, (_, next) {
      if (next is AsyncData && next.value == true) {
        context.go('/login'); // volver a login tras verificar
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content:         Text('¡Cuenta verificada! Inicia sesión.'),
            backgroundColor: Color(0xFF10B981),
          ),
        );
      } else if (next is AsyncError) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content:         Text(next.error.toString()),
            backgroundColor: const Color(0xFFEF4444),
          ),
        );
      }
    });

    return Scaffold(
      appBar: AppBar(leading: const BackButton()),
      body: SafeArea(
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 28, vertical: 16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const SizedBox(height: 12),
              const Text('Verifica tu correo',
                  style: TextStyle(fontSize: 24, fontWeight: FontWeight.w800,
                      color: AppColors.textPrimary, letterSpacing: -0.5)),
              const SizedBox(height: 8),
              Text.rich(
                TextSpan(
                  text: 'Enviamos un código de 6 dígitos a\n',
                  style: const TextStyle(fontSize: 14, color: AppColors.textSecondary),
                  children: [
                    TextSpan(
                      text:  widget.email,
                      style: const TextStyle(
                          fontWeight: FontWeight.w700,
                          color: AppColors.textPrimary),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 32),

              // OTP inputs
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: List.generate(6, (i) => _OtpBox(
                  controller: _ctrls[i],
                  focusNode:  _nodes[i],
                  onChanged:  (v) => _onDigit(i, v),
                  onBackspace: () => _onBackspace(i),
                )),
              ),
              const SizedBox(height: 32),

              ElevatedButton(
                onPressed: (_code.length == 6 && !isLoading) ? _submit : null,
                child: isLoading
                    ? const SizedBox(width: 22, height: 22,
                        child: CircularProgressIndicator(strokeWidth: 2.5,
                            color: Colors.white))
                    : const Text('Verificar código'),
              ),
              const SizedBox(height: 16),
              Center(
                child: TextButton(
                  onPressed: () {},
                  child: const Text('¿No llegó? Reenviar código',
                      style: TextStyle(color: AppColors.primary,
                          fontWeight: FontWeight.w600)),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _OtpBox extends StatelessWidget {
  final TextEditingController controller;
  final FocusNode             focusNode;
  final ValueChanged<String>  onChanged;
  final VoidCallback          onBackspace;

  const _OtpBox({
    required this.controller,
    required this.focusNode,
    required this.onChanged,
    required this.onBackspace,
  });

  @override
  Widget build(BuildContext context) {
    final hasFocus = focusNode.hasFocus;
    final hasValue = controller.text.isNotEmpty;

    return SizedBox(
      width: 46, height: 54,
      child: KeyboardListener(
        focusNode: FocusNode(),
        onKeyEvent: (event) {
          if (event is KeyDownEvent &&
              event.logicalKey == LogicalKeyboardKey.backspace) {
            onBackspace();
          }
        },
        child: TextField(
          controller:   controller,
          focusNode:    focusNode,
          textAlign:    TextAlign.center,
          keyboardType: TextInputType.number,
          maxLength:    1,
          inputFormatters: [FilteringTextInputFormatter.digitsOnly],
          onChanged:    onChanged,
          style: TextStyle(
            fontSize:   20,
            fontWeight: FontWeight.w800,
            color:      hasValue ? AppColors.primary : AppColors.textPrimary,
          ),
          decoration: InputDecoration(
            counterText: '',
            filled:      true,
            fillColor:   hasValue ? AppColors.primaryLight : null,
            enabledBorder: OutlineInputBorder(
              borderRadius: BorderRadius.circular(12),
              borderSide: BorderSide(
                color: hasValue ? AppColors.primary : AppColors.border,
                width: hasValue ? 1.5 : 1,
              ),
            ),
            focusedBorder: OutlineInputBorder(
              borderRadius: BorderRadius.circular(12),
              borderSide: const BorderSide(color: AppColors.primary, width: 2),
            ),
          ),
        ),
      ),
    );
  }
}
```

- [ ] **Step 5: Verificar visualmente**

```bash
flutter run
```

Navegar desde Register → verás la pantalla OTP con 6 cuadrados.

- [ ] **Step 6: Commit**

```bash
git add anemiaguard_mobile/lib/features/auth/verify_email/ anemiaguard_mobile/test/features/auth/verify_email_notifier_test.dart
git commit -m "feat(mobile): add VerifyEmailScreen (OTP 6 digits) + tests"
```

---

## Task 10: Auth — ForgotPasswordScreen

**Files:**
- Create: `anemiaguard_mobile/lib/features/auth/forgot_password/forgot_password_screen.dart`
- Create: `anemiaguard_mobile/lib/features/auth/forgot_password/forgot_password_notifier.dart`

- [ ] **Step 1: Crear forgot_password_notifier.dart**

```dart
// lib/features/auth/forgot_password/forgot_password_notifier.dart
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/network/api_client.dart';

final forgotPasswordProvider =
    StateNotifierProvider.autoDispose<ForgotPasswordNotifier, AsyncValue<bool>>(
  (ref) => ForgotPasswordNotifier(ref.read(apiClientProvider)),
);

class ForgotPasswordNotifier extends StateNotifier<AsyncValue<bool>> {
  final ApiClient _api;
  ForgotPasswordNotifier(this._api) : super(const AsyncData(false));

  Future<void> send(String email) async {
    final rx = RegExp(r'^[\w\.-]+@[\w\.-]+\.\w+$');
    if (!rx.hasMatch(email)) {
      state = AsyncError('Ingresa un correo válido', StackTrace.current);
      return;
    }
    state = const AsyncLoading();
    try {
      await _api.forgotPassword(email);
      state = const AsyncData(true);
    } catch (e, st) {
      state = AsyncError('No pudimos enviar el enlace. Intenta de nuevo.', st);
    }
  }
}
```

- [ ] **Step 2: Crear forgot_password_screen.dart**

```dart
// lib/features/auth/forgot_password/forgot_password_screen.dart
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../../core/theme/app_colors.dart';
import 'forgot_password_notifier.dart';

class ForgotPasswordScreen extends ConsumerStatefulWidget {
  const ForgotPasswordScreen({super.key});

  @override
  ConsumerState<ForgotPasswordScreen> createState() =>
      _ForgotPasswordScreenState();
}

class _ForgotPasswordScreenState extends ConsumerState<ForgotPasswordScreen> {
  final _emailCtrl = TextEditingController();

  @override
  void dispose() {
    _emailCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final state   = ref.watch(forgotPasswordProvider);
    final sent    = state is AsyncData && (state as AsyncData<bool>).value;
    final loading = state is AsyncLoading;

    ref.listen<AsyncValue<bool>>(forgotPasswordProvider, (_, next) {
      if (next is AsyncError) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text(next.error.toString()),
              backgroundColor: const Color(0xFFEF4444)),
        );
      }
    });

    return Scaffold(
      appBar: AppBar(leading: const BackButton()),
      body: SafeArea(
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 28, vertical: 16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Container(
                width: 52, height: 52,
                decoration: BoxDecoration(
                  color:        AppColors.primaryLight,
                  borderRadius: BorderRadius.circular(15),
                ),
                child: const Icon(Icons.lock_outline,
                    color: AppColors.primary, size: 24),
              ),
              const SizedBox(height: 20),
              const Text('¿Olvidaste tu contraseña?',
                  style: TextStyle(fontSize: 22, fontWeight: FontWeight.w800,
                      color: AppColors.textPrimary, letterSpacing: -0.4)),
              const SizedBox(height: 8),
              const Text(
                'Ingresa tu correo y te enviaremos un enlace de restablecimiento.',
                style: TextStyle(fontSize: 14, color: AppColors.textSecondary,
                    height: 1.6),
              ),
              const SizedBox(height: 28),

              if (!sent) ...[
                const Text('Correo institucional',
                    style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600,
                        color: AppColors.textPrimary)),
                const SizedBox(height: 6),
                TextField(
                  controller:   _emailCtrl,
                  keyboardType: TextInputType.emailAddress,
                  decoration:   const InputDecoration(
                    hintText: 'usuario@desco.org'),
                ),
                const SizedBox(height: 24),
                ElevatedButton(
                  onPressed: loading ? null :
                      () => ref.read(forgotPasswordProvider.notifier)
                          .send(_emailCtrl.text.trim()),
                  child: loading
                      ? const SizedBox(width: 22, height: 22,
                          child: CircularProgressIndicator(
                              strokeWidth: 2.5, color: Colors.white))
                      : const Text('Enviar enlace'),
                ),
              ] else ...[
                // Estado éxito
                Container(
                  padding:      const EdgeInsets.all(16),
                  decoration:   BoxDecoration(
                    color:        const Color(0xFFF0FDF4),
                    borderRadius: BorderRadius.circular(14),
                    border:       Border.all(color: const Color(0xFFBBF7D0)),
                  ),
                  child: Row(
                    children: [
                      Container(
                        width: 32, height: 32,
                        decoration: BoxDecoration(
                          color:        const Color(0xFF10B981).withOpacity(0.15),
                          borderRadius: BorderRadius.circular(8),
                        ),
                        child: const Icon(Icons.check,
                            color: Color(0xFF10B981), size: 16),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            const Text('Enlace enviado',
                                style: TextStyle(fontSize: 13,
                                    fontWeight: FontWeight.w700,
                                    color: Color(0xFF166534))),
                            const SizedBox(height: 2),
                            Text(
                              'Revisa tu bandeja en ${_emailCtrl.text}',
                              style: const TextStyle(
                                  fontSize: 12, color: Color(0xFF16A34A)),
                            ),
                          ],
                        ),
                      ),
                    ],
                  ),
                ),
                const SizedBox(height: 24),
                ElevatedButton(
                  onPressed: () => context.go('/login'),
                  child: const Text('Volver al login'),
                ),
              ],
              const SizedBox(height: 12),
              if (!sent)
                Center(
                  child: Text(
                    'El enlace expira en 30 minutos',
                    style: TextStyle(fontSize: 12,
                        color: AppColors.textMuted),
                  ),
                ),
            ],
          ),
        ),
      ),
    );
  }
}
```

- [ ] **Step 3: Verificar**

```bash
flutter analyze lib/features/auth/
flutter test test/features/auth/ -v
```

Esperado: sin errores, todos los tests pasan.

- [ ] **Step 4: Commit**

```bash
git add anemiaguard_mobile/lib/features/auth/forgot_password/
git commit -m "feat(mobile): add ForgotPasswordScreen + notifier"
```

---

## Task 11: Integración final Sprint 1 — smoke test completo

- [ ] **Step 1: Generar código pendiente**

```bash
cd anemiaguard_mobile
dart run build_runner build --delete-conflicting-outputs
```

- [ ] **Step 2: Análisis estático**

```bash
flutter analyze
```

Esperado: `No issues found!` o solo warnings de `print`.

- [ ] **Step 3: Correr todos los tests**

```bash
flutter test -v
```

Esperado: todos los tests de `test/core/` y `test/features/auth/` pasan.

- [ ] **Step 4: Verificar flujo completo en dispositivo/emulador**

```bash
flutter run
```

Flujo a verificar:
1. App abre → pantalla Login
2. Tocar "Crear cuenta" → Register paso 1
3. Completar paso 1, 2, 3 → navega a VerifyEmail
4. Pantalla OTP muestra 6 cuadros, botón habilitado al llenar todos
5. Tocar "¿Olvidaste?" en Login → ForgotPassword
6. Ingresar email → estado "Enviado"
7. Login exitoso (con backend) → redirige a `/home` según rol

- [ ] **Step 5: Commit final del sprint**

```bash
git add anemiaguard_mobile/
git commit -m "feat(mobile): Sprint 1 complete — Foundation + Auth flow"
```

---

## Sprints siguientes (índice)

| Sprint | Contenido | Plan |
|---|---|---|
| **Sprint 2** | PROMOTOR: HomeScreen, ChildrenScreen, NewVisitScreen + integración cámara, SyncScreen | `2026-06-01-mobile-sprint2-promotor.md` |
| **Sprint 3** | MEDICO: MedicoHomeScreen, ReferralsScreen, AttendReferralScreen, ProfileScreen | `2026-06-01-mobile-sprint3-medico.md` |
| **Sprint 4** | Offline sync completo (ConnectivityPlus + SyncService), push notifications, polish | `2026-06-01-mobile-sprint4-sync-polish.md` |

---

*Plan generado el 2026-06-01 · AnemiaguardV2 · Flutter + Riverpod + Drift*
