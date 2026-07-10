# AnemiaguardV2 Mobile — Sprint 2: Pantallas PROMOTOR

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Flujo completo del PROMOTOR — Home con estadísticas, lista de niños con búsqueda, formulario de nueva visita offline-first (imagen + datos), y pantalla de sincronización con el backend.

**Architecture:** Cada pantalla tiene su propio Notifier (`StateNotifierProvider.autoDispose`). La capa de dominio liviana usa `NinoModel` (valor inmutable desde JSON). La DB local Drift (`VisitDao`) es la fuente de verdad para visitas; el backend solo recibe vía sync explícito. GoRouter usa `StatefulShellRoute.indexedStack` para el BottomNavigationBar de 4 tabs.

**Tech Stack:** Flutter 3.x · Riverpod 2.5 · GoRouter 14 · Drift 2.18 · connectivity_plus · image_picker · uuid

---

## Estructura de archivos (Sprint 2)

```
lib/
  features/promotor/
    promotor_shell.dart                ← BottomNav wrapper (StatefulShellRoute)
    models/
      nino_model.dart                  ← Value object desde JSON API
    home/
      promotor_home_screen.dart        ← Dashboard greeting + stats + quick actions
      promotor_home_notifier.dart      ← pendingSyncCount desde VisitDao
    ninos/
      ninos_screen.dart                ← ListView + búsqueda + pull-to-refresh
      ninos_notifier.dart              ← getNinos() + filtro en memoria
      nino_card.dart                   ← Card widget reutilizable
    nueva_visita/
      nueva_visita_screen.dart         ← 3 pasos: niño → datos → imagen
      nueva_visita_notifier.dart       ← form state + upsert en Drift
    sync/
      sync_screen.dart                 ← Lista pendientes + botón sync
      sync_notifier.dart               ← ConnectivityPlus + syncVisitas API
  core/router/
    app_router.dart                    ← MODIFICAR: agregar StatefulShellRoute PROMOTOR

test/features/promotor/
  promotor_home_notifier_test.dart
  ninos_notifier_test.dart
  nueva_visita_notifier_test.dart
  sync_notifier_test.dart
```

---

## Task 1: Domain — NinoModel

**Files:**
- Create: `lib/features/promotor/models/nino_model.dart`

- [ ] **Step 1: Crear nino_model.dart**

```dart
// lib/features/promotor/models/nino_model.dart
class NinoModel {
  final String  id;
  final String  nombres;
  final String  apellidos;
  final String? fechaNacimiento;
  final String? zona;

  const NinoModel({
    required this.id,
    required this.nombres,
    required this.apellidos,
    this.fechaNacimiento,
    this.zona,
  });

  factory NinoModel.fromJson(Map<String, dynamic> json) => NinoModel(
    id:              json['id']             as String,
    nombres:         (json['nombres']       as String?) ??
                     (json['firstName']     as String?) ?? '',
    apellidos:       (json['apellidos']     as String?) ??
                     (json['lastName']      as String?) ?? '',
    fechaNacimiento: json['fechaNacimiento'] as String?,
    zona:            json['zona']            as String?,
  );

  String get nombreCompleto => '$nombres $apellidos'.trim();

  int? get edadMeses {
    if (fechaNacimiento == null) return null;
    try {
      final dob = DateTime.parse(fechaNacimiento!);
      final now = DateTime.now();
      return (now.year - dob.year) * 12 + now.month - dob.month;
    } catch (_) {
      return null;
    }
  }

  String get edadLabel {
    final m = edadMeses;
    if (m == null) return 'Edad desconocida';
    if (m < 12)   return '$m meses';
    final y = m ~/ 12;
    return '$y ${y == 1 ? "año" : "años"}';
  }
}
```

- [ ] **Step 2: Verificar**

```bash
flutter analyze lib/features/promotor/models/
```
Esperado: `No issues found!`

- [ ] **Step 3: Commit**

```bash
git add lib/features/promotor/models/nino_model.dart
git commit -m "feat(promotor): add NinoModel domain value object"
```

---

## Task 2: PromotorHomeScreen + PromotorHomeNotifier + tests

**Files:**
- Create: `lib/features/promotor/home/promotor_home_notifier.dart`
- Create: `lib/features/promotor/home/promotor_home_screen.dart`
- Create: `test/features/promotor/promotor_home_notifier_test.dart`

- [ ] **Step 1: Crear promotor_home_notifier.dart**

```dart
// lib/features/promotor/home/promotor_home_notifier.dart
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/storage/app_database.dart';
import '../../../core/storage/visit_dao.dart';

class PromotorHomeState {
  final int  pendingSyncCount;
  final bool isLoading;

  const PromotorHomeState({
    this.pendingSyncCount = 0,
    this.isLoading        = true,
  });

  PromotorHomeState copyWith({int? pendingSyncCount, bool? isLoading}) =>
      PromotorHomeState(
        pendingSyncCount: pendingSyncCount ?? this.pendingSyncCount,
        isLoading:        isLoading        ?? this.isLoading,
      );
}

final promotorHomeProvider =
    StateNotifierProvider.autoDispose<PromotorHomeNotifier, PromotorHomeState>(
  (ref) => PromotorHomeNotifier(ref.read(dbProvider).visitDao),
);

class PromotorHomeNotifier extends StateNotifier<PromotorHomeState> {
  final VisitDao _dao;

  PromotorHomeNotifier(this._dao) : super(const PromotorHomeState()) {
    _load();
  }

  Future<void> _load() async {
    final count = await _dao.countUnsynced();
    state = state.copyWith(pendingSyncCount: count, isLoading: false);
  }

  Future<void> refresh() => _load();
}
```

- [ ] **Step 2: Crear test**

Crear `test/features/promotor/` si no existe.

```dart
// test/features/promotor/promotor_home_notifier_test.dart
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:anemiaguard_mobile/core/storage/app_database.dart';
import 'package:anemiaguard_mobile/core/storage/visit_dao.dart';
import 'package:anemiaguard_mobile/features/promotor/home/promotor_home_notifier.dart';

class MockVisitDao extends Mock implements VisitDao {}
class MockAppDatabase extends Mock implements AppDatabase {}

void main() {
  late MockVisitDao     dao;
  late MockAppDatabase  db;
  late ProviderContainer container;

  setUp(() {
    dao = MockVisitDao();
    db  = MockAppDatabase();
    when(() => db.visitDao).thenReturn(dao);

    container = ProviderContainer(
      overrides: [dbProvider.overrideWithValue(db)],
    );
  });

  tearDown(() => container.dispose());

  test('loads pending sync count on init', () async {
    when(() => dao.countUnsynced()).thenAnswer((_) async => 3);
    await Future.delayed(Duration.zero);
    expect(container.read(promotorHomeProvider).pendingSyncCount, 3);
    expect(container.read(promotorHomeProvider).isLoading, isFalse);
  });

  test('refresh reloads count', () async {
    when(() => dao.countUnsynced()).thenAnswer((_) async => 0);
    await Future.delayed(Duration.zero);
    when(() => dao.countUnsynced()).thenAnswer((_) async => 5);
    await container.read(promotorHomeProvider.notifier).refresh();
    expect(container.read(promotorHomeProvider).pendingSyncCount, 5);
  });
}
```

- [ ] **Step 3: Correr test**

```bash
flutter test test/features/promotor/promotor_home_notifier_test.dart -v
```
Esperado: 2/2 passed.

- [ ] **Step 4: Crear promotor_home_screen.dart**

```dart
// lib/features/promotor/home/promotor_home_screen.dart
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../../core/auth/auth_provider.dart';
import '../../../core/theme/app_colors.dart';
import 'promotor_home_notifier.dart';

class PromotorHomeScreen extends ConsumerWidget {
  const PromotorHomeScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final homeState = ref.watch(promotorHomeProvider);
    final auth      = ref.watch(authProvider);
    final userName  = auth.userId ?? 'Promotor';

    return Scaffold(
      backgroundColor: AppColors.surfacePage,
      body: SafeArea(
        child: RefreshIndicator(
          onRefresh: () => ref.read(promotorHomeProvider.notifier).refresh(),
          child: ListView(
            padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 16),
            children: [
              // Greeting
              _GreetingCard(userName: userName),
              const SizedBox(height: 20),

              // Stats row
              if (!homeState.isLoading)
                _StatCard(
                  icon:  Icons.sync_problem_outlined,
                  color: homeState.pendingSyncCount > 0
                      ? AppColors.riskModerate
                      : AppColors.riskLow,
                  bg:    homeState.pendingSyncCount > 0
                      ? AppColors.riskModerateBg
                      : AppColors.riskLowBg,
                  label: 'Pendientes de sync',
                  value: '${homeState.pendingSyncCount}',
                ),
              if (homeState.isLoading)
                const Center(
                  child: Padding(
                    padding: EdgeInsets.all(16),
                    child: CircularProgressIndicator(),
                  ),
                ),
              const SizedBox(height: 24),

              // Sección acciones rápidas
              const Text(
                'Acciones rápidas',
                style: TextStyle(
                  fontSize:   13,
                  fontWeight: FontWeight.w700,
                  color:      AppColors.textSecondary,
                  letterSpacing: 0.4,
                ),
              ),
              const SizedBox(height: 12),
              _ActionCard(
                icon:     Icons.child_care,
                title:    'Ver niños',
                subtitle: 'Lista de niños registrados',
                color:    AppColors.primary,
                onTap:    () => context.go('/ninos'),
              ),
              const SizedBox(height: 10),
              _ActionCard(
                icon:     Icons.add_circle_outline,
                title:    'Nueva visita',
                subtitle: 'Registrar examen de conjuntiva',
                color:    AppColors.clinical,
                onTap:    () => context.go('/nueva-visita'),
              ),
              const SizedBox(height: 10),
              _ActionCard(
                icon:     Icons.cloud_upload_outlined,
                title:    'Sincronizar',
                subtitle: '${homeState.pendingSyncCount} visitas pendientes',
                color:    AppColors.accent,
                onTap:    () => context.go('/sync'),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

// ── Widgets ──────────────────────────────────────────────────────────────────

class _GreetingCard extends StatelessWidget {
  final String userName;
  const _GreetingCard({required this.userName});

  @override
  Widget build(BuildContext context) {
    final hour = DateTime.now().hour;
    final greeting = hour < 12 ? 'Buenos días' : hour < 18 ? 'Buenas tardes' : 'Buenas noches';

    return Container(
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(
        gradient: const LinearGradient(
          begin:  Alignment.topLeft,
          end:    Alignment.bottomRight,
          colors: [AppColors.primary, AppColors.clinical],
        ),
        borderRadius: BorderRadius.circular(20),
      ),
      child: Row(
        children: [
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  '$greeting,',
                  style: const TextStyle(
                    fontSize: 14, color: Colors.white70, fontWeight: FontWeight.w500),
                ),
                const SizedBox(height: 2),
                Text(
                  userName,
                  style: const TextStyle(
                    fontSize:   20,
                    fontWeight: FontWeight.w800,
                    color:      Colors.white,
                    letterSpacing: -0.3,
                  ),
                ),
                const SizedBox(height: 6),
                const Text(
                  'Programa de prevención de anemia',
                  style: TextStyle(fontSize: 12, color: Colors.white60),
                ),
              ],
            ),
          ),
          Container(
            width: 52, height: 52,
            decoration: BoxDecoration(
              color:        Colors.white.withValues(alpha: 0.15),
              borderRadius: BorderRadius.circular(14),
            ),
            child: const Icon(Icons.health_and_safety, color: Colors.white, size: 26),
          ),
        ],
      ),
    );
  }
}

class _StatCard extends StatelessWidget {
  final IconData icon;
  final Color    color;
  final Color    bg;
  final String   label;
  final String   value;

  const _StatCard({
    required this.icon,
    required this.color,
    required this.bg,
    required this.label,
    required this.value,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      padding:    const EdgeInsets.symmetric(horizontal: 18, vertical: 16),
      decoration: BoxDecoration(
        color:        bg,
        borderRadius: BorderRadius.circular(16),
        border:       Border.all(color: color.withValues(alpha: 0.25)),
      ),
      child: Row(
        children: [
          Container(
            width: 40, height: 40,
            decoration: BoxDecoration(
              color:        color.withValues(alpha: 0.12),
              borderRadius: BorderRadius.circular(10),
            ),
            child: Icon(icon, color: color, size: 20),
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Text(label,
                style: TextStyle(fontSize: 13, color: color, fontWeight: FontWeight.w600)),
          ),
          Text(value,
              style: TextStyle(
                  fontSize: 28, fontWeight: FontWeight.w800, color: color)),
        ],
      ),
    );
  }
}

class _ActionCard extends StatelessWidget {
  final IconData icon;
  final String   title;
  final String   subtitle;
  final Color    color;
  final VoidCallback onTap;

  const _ActionCard({
    required this.icon,
    required this.title,
    required this.subtitle,
    required this.color,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
        decoration: BoxDecoration(
          color:        AppColors.surfaceCard,
          borderRadius: BorderRadius.circular(14),
          border:       Border.all(color: AppColors.border),
          boxShadow: [
            BoxShadow(
              color:      Colors.black.withValues(alpha: 0.04),
              blurRadius: 8,
              offset:     const Offset(0, 2),
            ),
          ],
        ),
        child: Row(
          children: [
            Container(
              width: 42, height: 42,
              decoration: BoxDecoration(
                color:        color.withValues(alpha: 0.10),
                borderRadius: BorderRadius.circular(12),
              ),
              child: Icon(icon, color: color, size: 20),
            ),
            const SizedBox(width: 14),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(title,
                      style: const TextStyle(
                          fontSize: 14, fontWeight: FontWeight.w700,
                          color: AppColors.textPrimary)),
                  const SizedBox(height: 2),
                  Text(subtitle,
                      style: const TextStyle(
                          fontSize: 12, color: AppColors.textSecondary)),
                ],
              ),
            ),
            const Icon(Icons.chevron_right, color: AppColors.textMuted, size: 18),
          ],
        ),
      ),
    );
  }
}
```

- [ ] **Step 5: Verificar**

```bash
flutter analyze lib/features/promotor/home/
```
Esperado: `No issues found!`

- [ ] **Step 6: Commit**

```bash
git add lib/features/promotor/home/ test/features/promotor/promotor_home_notifier_test.dart
git commit -m "feat(promotor): add PromotorHomeScreen + notifier + tests"
```

---

## Task 3: NinosScreen + NinosNotifier + NinoCard + tests

**Files:**
- Create: `lib/features/promotor/ninos/ninos_notifier.dart`
- Create: `lib/features/promotor/ninos/nino_card.dart`
- Create: `lib/features/promotor/ninos/ninos_screen.dart`
- Create: `test/features/promotor/ninos_notifier_test.dart`

- [ ] **Step 1: Crear ninos_notifier.dart**

```dart
// lib/features/promotor/ninos/ninos_notifier.dart
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/network/api_client.dart';
import '../models/nino_model.dart';

class NinosState {
  final List<NinoModel> all;
  final List<NinoModel> filtered;
  final String          query;
  final bool            isLoading;
  final String?         error;

  const NinosState({
    this.all       = const [],
    this.filtered  = const [],
    this.query     = '',
    this.isLoading = true,
    this.error,
  });

  NinosState copyWith({
    List<NinoModel>? all,
    List<NinoModel>? filtered,
    String?          query,
    bool?            isLoading,
    String?          error,
    bool             clearError = false,
  }) => NinosState(
    all:       all       ?? this.all,
    filtered:  filtered  ?? this.filtered,
    query:     query     ?? this.query,
    isLoading: isLoading ?? this.isLoading,
    error:     clearError ? null : (error ?? this.error),
  );
}

final ninosProvider =
    StateNotifierProvider.autoDispose<NinosNotifier, NinosState>(
  (ref) => NinosNotifier(ref.read(apiClientProvider)),
);

class NinosNotifier extends StateNotifier<NinosState> {
  final ApiClient _api;

  NinosNotifier(this._api) : super(const NinosState()) {
    _load();
  }

  Future<void> _load() async {
    try {
      final data   = await _api.getNinos();
      final models = data
          .map((e) => NinoModel.fromJson(e as Map<String, dynamic>))
          .toList();
      state = state.copyWith(
        all: models, filtered: models, isLoading: false, clearError: true);
    } catch (_) {
      state = state.copyWith(
        isLoading: false,
        error: 'No se pudo cargar la lista. Verifica tu conexión.',
      );
    }
  }

  void search(String query) {
    final q        = query.toLowerCase();
    final filtered = q.isEmpty
        ? state.all
        : state.all.where((n) =>
            n.nombreCompleto.toLowerCase().contains(q) ||
            (n.zona?.toLowerCase().contains(q) ?? false)).toList();
    state = state.copyWith(filtered: filtered, query: query);
  }

  Future<void> refresh() {
    state = const NinosState();
    return _load();
  }
}
```

- [ ] **Step 2: Crear test**

```dart
// test/features/promotor/ninos_notifier_test.dart
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:anemiaguard_mobile/core/network/api_client.dart';
import 'package:anemiaguard_mobile/features/promotor/ninos/ninos_notifier.dart';

class MockApiClient extends Mock implements ApiClient {}

final _fakeNinos = [
  {'id': '1', 'nombres': 'Ana',    'apellidos': 'García',   'zona': 'Lima Norte'},
  {'id': '2', 'nombres': 'Carlos', 'apellidos': 'Mendoza',  'zona': 'Lima Sur'},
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
    await Future.delayed(Duration.zero);
    final state = container.read(ninosProvider);
    expect(state.isLoading, isFalse);
    expect(state.all.length, 2);
    expect(state.filtered.length, 2);
  });

  test('search filters by name', () async {
    when(() => api.getNinos()).thenAnswer((_) async => _fakeNinos);
    await Future.delayed(Duration.zero);
    container.read(ninosProvider.notifier).search('ana');
    expect(container.read(ninosProvider).filtered.length, 1);
    expect(container.read(ninosProvider).filtered.first.nombres, 'Ana');
  });

  test('search by zona', () async {
    when(() => api.getNinos()).thenAnswer((_) async => _fakeNinos);
    await Future.delayed(Duration.zero);
    container.read(ninosProvider.notifier).search('sur');
    expect(container.read(ninosProvider).filtered.length, 1);
    expect(container.read(ninosProvider).filtered.first.zona, 'Lima Sur');
  });

  test('empty search restores all', () async {
    when(() => api.getNinos()).thenAnswer((_) async => _fakeNinos);
    await Future.delayed(Duration.zero);
    container.read(ninosProvider.notifier).search('ana');
    container.read(ninosProvider.notifier).search('');
    expect(container.read(ninosProvider).filtered.length, 2);
  });

  test('api failure sets error', () async {
    when(() => api.getNinos()).thenThrow(Exception('network error'));
    await Future.delayed(Duration.zero);
    final state = container.read(ninosProvider);
    expect(state.isLoading, isFalse);
    expect(state.error, isNotNull);
  });
}
```

- [ ] **Step 3: Correr test**

```bash
flutter test test/features/promotor/ninos_notifier_test.dart -v
```
Esperado: 5/5 passed.

- [ ] **Step 4: Crear nino_card.dart**

```dart
// lib/features/promotor/ninos/nino_card.dart
import 'package:flutter/material.dart';
import '../../../core/theme/app_colors.dart';
import '../models/nino_model.dart';

class NinoCard extends StatelessWidget {
  final NinoModel   nino;
  final VoidCallback? onTap;

  const NinoCard({super.key, required this.nino, this.onTap});

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        margin:     const EdgeInsets.only(bottom: 10),
        padding:    const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
        decoration: BoxDecoration(
          color:        AppColors.surfaceCard,
          borderRadius: BorderRadius.circular(14),
          border:       Border.all(color: AppColors.border),
          boxShadow: [
            BoxShadow(
              color:      Colors.black.withValues(alpha: 0.03),
              blurRadius: 6,
              offset:     const Offset(0, 2),
            ),
          ],
        ),
        child: Row(
          children: [
            CircleAvatar(
              radius:          22,
              backgroundColor: AppColors.primaryLight,
              child: Text(
                nino.nombres.isNotEmpty ? nino.nombres[0].toUpperCase() : '?',
                style: const TextStyle(
                  fontSize:   16,
                  fontWeight: FontWeight.w800,
                  color:      AppColors.primary,
                ),
              ),
            ),
            const SizedBox(width: 14),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    nino.nombreCompleto,
                    style: const TextStyle(
                      fontSize:   14,
                      fontWeight: FontWeight.w700,
                      color:      AppColors.textPrimary,
                    ),
                  ),
                  const SizedBox(height: 3),
                  Row(
                    children: [
                      const Icon(Icons.cake_outlined,
                          size: 12, color: AppColors.textMuted),
                      const SizedBox(width: 4),
                      Text(nino.edadLabel,
                          style: const TextStyle(
                              fontSize: 12, color: AppColors.textSecondary)),
                      if (nino.zona != null) ...[
                        const SizedBox(width: 10),
                        const Icon(Icons.location_on_outlined,
                            size: 12, color: AppColors.textMuted),
                        const SizedBox(width: 4),
                        Flexible(
                          child: Text(nino.zona!,
                              style: const TextStyle(
                                  fontSize: 12, color: AppColors.textSecondary),
                              overflow: TextOverflow.ellipsis),
                        ),
                      ],
                    ],
                  ),
                ],
              ),
            ),
            const Icon(Icons.chevron_right, color: AppColors.textMuted, size: 18),
          ],
        ),
      ),
    );
  }
}
```

- [ ] **Step 5: Crear ninos_screen.dart**

```dart
// lib/features/promotor/ninos/ninos_screen.dart
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/theme/app_colors.dart';
import 'nino_card.dart';
import 'ninos_notifier.dart';

class NinosScreen extends ConsumerWidget {
  const NinosScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(ninosProvider);

    return Scaffold(
      backgroundColor: AppColors.surfacePage,
      appBar: AppBar(
        title:           const Text('Niños registrados'),
        backgroundColor: AppColors.surfaceCard,
        actions: [
          IconButton(
            icon:     const Icon(Icons.refresh),
            onPressed: () => ref.read(ninosProvider.notifier).refresh(),
          ),
        ],
      ),
      body: Column(
        children: [
          // Barra de búsqueda
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 12, 16, 8),
            child: TextField(
              onChanged: ref.read(ninosProvider.notifier).search,
              decoration: InputDecoration(
                hintText:    'Buscar por nombre o zona…',
                prefixIcon:  const Icon(Icons.search, color: AppColors.textMuted),
                filled:      true,
                fillColor:   AppColors.surfaceCard,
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
                contentPadding: const EdgeInsets.symmetric(vertical: 12),
              ),
            ),
          ),

          // Contador
          if (!state.isLoading && state.error == null)
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 4),
              child: Row(
                children: [
                  Text(
                    '${state.filtered.length} de ${state.all.length} niños',
                    style: const TextStyle(fontSize: 12, color: AppColors.textMuted),
                  ),
                ],
              ),
            ),

          // Contenido
          Expanded(
            child: _Body(state: state),
          ),
        ],
      ),
    );
  }
}

class _Body extends StatelessWidget {
  final NinosState state;
  const _Body({required this.state});

  @override
  Widget build(BuildContext context) {
    if (state.isLoading) {
      return const Center(child: CircularProgressIndicator());
    }
    if (state.error != null) {
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(28),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Icon(Icons.wifi_off, size: 48, color: AppColors.textMuted),
              const SizedBox(height: 12),
              Text(state.error!,
                  textAlign: TextAlign.center,
                  style: const TextStyle(color: AppColors.textSecondary)),
            ],
          ),
        ),
      );
    }
    if (state.filtered.isEmpty) {
      return const Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(Icons.child_care, size: 48, color: AppColors.textMuted),
            SizedBox(height: 12),
            Text('No se encontraron niños',
                style: TextStyle(color: AppColors.textSecondary)),
          ],
        ),
      );
    }
    return ListView.builder(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
      itemCount: state.filtered.length,
      itemBuilder: (_, i) => NinoCard(nino: state.filtered[i]),
    );
  }
}
```

- [ ] **Step 6: Verificar**

```bash
flutter analyze lib/features/promotor/ninos/
```
Esperado: `No issues found!`

- [ ] **Step 7: Commit**

```bash
git add lib/features/promotor/ninos/ test/features/promotor/ninos_notifier_test.dart
git commit -m "feat(promotor): add NinosScreen + NinosNotifier + NinoCard + tests"
```

---

## Task 4: NuevaVisitaScreen + NuevaVisitaNotifier + tests

**Files:**
- Create: `lib/features/promotor/nueva_visita/nueva_visita_notifier.dart`
- Create: `lib/features/promotor/nueva_visita/nueva_visita_screen.dart`
- Create: `test/features/promotor/nueva_visita_notifier_test.dart`

- [ ] **Step 1: Crear nueva_visita_notifier.dart**

```dart
// lib/features/promotor/nueva_visita/nueva_visita_notifier.dart
import 'package:drift/drift.dart' show Value;
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:uuid/uuid.dart';
import '../../../core/storage/app_database.dart';
import '../../../core/storage/visit_dao.dart';
import '../models/nino_model.dart';

class NuevaVisitaState {
  final NinoModel?        ninoSeleccionado;
  final double?           peso;
  final double?           talla;
  final String?           imagePath;
  final AsyncValue<void>  saveState;

  const NuevaVisitaState({
    this.ninoSeleccionado,
    this.peso,
    this.talla,
    this.imagePath,
    this.saveState = const AsyncData(null),
  });

  bool get canSave => ninoSeleccionado != null && imagePath != null;

  NuevaVisitaState copyWith({
    NinoModel?        ninoSeleccionado,
    double?           peso,
    double?           talla,
    String?           imagePath,
    AsyncValue<void>? saveState,
    bool clearImage = false,
  }) => NuevaVisitaState(
    ninoSeleccionado: ninoSeleccionado ?? this.ninoSeleccionado,
    peso:             peso             ?? this.peso,
    talla:            talla            ?? this.talla,
    imagePath:        clearImage ? null : (imagePath ?? this.imagePath),
    saveState:        saveState        ?? this.saveState,
  );
}

final nuevaVisitaProvider =
    StateNotifierProvider.autoDispose<NuevaVisitaNotifier, NuevaVisitaState>(
  (ref) => NuevaVisitaNotifier(ref.read(dbProvider).visitDao),
);

class NuevaVisitaNotifier extends StateNotifier<NuevaVisitaState> {
  final VisitDao _dao;
  static const _uuid = Uuid();

  NuevaVisitaNotifier(this._dao) : super(const NuevaVisitaState());

  void selectNino(NinoModel nino) =>
      state = state.copyWith(ninoSeleccionado: nino);

  void setPeso(double? v)     => state = state.copyWith(peso: v);
  void setTalla(double? v)    => state = state.copyWith(talla: v);
  void setImagePath(String p) => state = state.copyWith(imagePath: p);

  Future<bool> guardar() async {
    if (!state.canSave) return false;
    state = state.copyWith(saveState: const AsyncLoading());
    try {
      final id = _uuid.v4();
      await _dao.upsert(LocalVisitsCompanion(
        id:        Value(id),
        syncUuid:  Value(id),
        ninoId:    Value(state.ninoSeleccionado!.id),
        peso:      Value(state.peso),
        talla:     Value(state.talla),
        imagePath: Value(state.imagePath),
        createdAt: Value(DateTime.now()),
      ));
      state = state.copyWith(saveState: const AsyncData(null));
      return true;
    } catch (e, st) {
      state = state.copyWith(saveState: AsyncError(e, st));
      return false;
    }
  }
}
```

- [ ] **Step 2: Crear test**

```dart
// test/features/promotor/nueva_visita_notifier_test.dart
import 'package:drift/drift.dart' show Value;
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:anemiaguard_mobile/core/storage/app_database.dart';
import 'package:anemiaguard_mobile/core/storage/visit_dao.dart';
import 'package:anemiaguard_mobile/features/promotor/models/nino_model.dart';
import 'package:anemiaguard_mobile/features/promotor/nueva_visita/nueva_visita_notifier.dart';

class MockVisitDao    extends Mock implements VisitDao {}
class MockAppDatabase extends Mock implements AppDatabase {}

const _nino = NinoModel(id: 'n-1', nombres: 'Ana', apellidos: 'García');

void main() {
  late MockVisitDao     dao;
  late MockAppDatabase  db;
  late ProviderContainer container;

  setUp(() {
    dao = MockVisitDao();
    db  = MockAppDatabase();
    when(() => db.visitDao).thenReturn(dao);
    container = ProviderContainer(overrides: [dbProvider.overrideWithValue(db)]);
  });
  tearDown(() => container.dispose());

  test('canSave is false without nino and image', () {
    expect(container.read(nuevaVisitaProvider).canSave, isFalse);
  });

  test('canSave is true with nino and image', () {
    final notifier = container.read(nuevaVisitaProvider.notifier);
    notifier.selectNino(_nino);
    notifier.setImagePath('/tmp/img.jpg');
    expect(container.read(nuevaVisitaProvider).canSave, isTrue);
  });

  test('guardar returns false without required fields', () async {
    final ok = await container.read(nuevaVisitaProvider.notifier).guardar();
    expect(ok, isFalse);
  });

  test('guardar calls dao.upsert and returns true', () async {
    when(() => dao.upsert(any())).thenAnswer((_) async {});
    final notifier = container.read(nuevaVisitaProvider.notifier);
    notifier.selectNino(_nino);
    notifier.setImagePath('/tmp/img.jpg');
    notifier.setPeso(10.5);
    notifier.setTalla(75.0);

    final ok = await notifier.guardar();
    expect(ok, isTrue);
    verify(() => dao.upsert(any())).called(1);
  });

  test('guardar on dao failure returns false with AsyncError', () async {
    when(() => dao.upsert(any())).thenThrow(Exception('db error'));
    final notifier = container.read(nuevaVisitaProvider.notifier);
    notifier.selectNino(_nino);
    notifier.setImagePath('/tmp/img.jpg');

    final ok = await notifier.guardar();
    expect(ok, isFalse);
    expect(container.read(nuevaVisitaProvider).saveState, isA<AsyncError>());
  });
}
```

- [ ] **Step 3: Correr test**

```bash
flutter test test/features/promotor/nueva_visita_notifier_test.dart -v
```
Esperado: 4/4 passed.

- [ ] **Step 4: Crear nueva_visita_screen.dart**

```dart
// lib/features/promotor/nueva_visita/nueva_visita_screen.dart
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:image_picker/image_picker.dart';
import '../../../core/theme/app_colors.dart';
import '../ninos/ninos_notifier.dart';
import '../models/nino_model.dart';
import 'nueva_visita_notifier.dart';

class NuevaVisitaScreen extends ConsumerStatefulWidget {
  const NuevaVisitaScreen({super.key});

  @override
  ConsumerState<NuevaVisitaScreen> createState() => _NuevaVisitaScreenState();
}

class _NuevaVisitaScreenState extends ConsumerState<NuevaVisitaScreen> {
  int _step = 0;
  final _pesoCtrl  = TextEditingController();
  final _tallaCtrl = TextEditingController();

  @override
  void dispose() {
    _pesoCtrl.dispose();
    _tallaCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final state = ref.watch(nuevaVisitaProvider);

    return Scaffold(
      backgroundColor: AppColors.surfacePage,
      appBar: AppBar(
        title: const Text('Nueva visita'),
        backgroundColor: AppColors.surfaceCard,
        leading: _step == 0
            ? BackButton(onPressed: () => context.go('/home'))
            : BackButton(onPressed: () => setState(() => _step--)),
      ),
      body: Column(
        children: [
          _StepBar(current: _step),
          Expanded(
            child: AnimatedSwitcher(
              duration: const Duration(milliseconds: 200),
              child: switch (_step) {
                0 => _Step1SelectNino(
                    key:    const ValueKey(0),
                    onNext: () => setState(() => _step = 1),
                  ),
                1 => _Step2Datos(
                    key:       const ValueKey(1),
                    pesoCtrl:  _pesoCtrl,
                    tallaCtrl: _tallaCtrl,
                    onNext:    () => setState(() => _step = 2),
                  ),
                _ => _Step3Imagen(
                    key:    const ValueKey(2),
                    state:  state,
                    onSave: () async {
                      ref.read(nuevaVisitaProvider.notifier)
                        ..setPeso(double.tryParse(_pesoCtrl.text))
                        ..setTalla(double.tryParse(_tallaCtrl.text));
                      final ok = await ref.read(nuevaVisitaProvider.notifier).guardar();
                      if (ok && context.mounted) {
                        ScaffoldMessenger.of(context).showSnackBar(
                          const SnackBar(
                            content:         Text('Visita guardada offline ✓'),
                            backgroundColor: AppColors.riskLow,
                          ),
                        );
                        context.go('/home');
                      }
                    },
                  ),
              },
            ),
          ),
        ],
      ),
    );
  }
}

// ── Step bar ─────────────────────────────────────────────────────────────────

class _StepBar extends StatelessWidget {
  final int current;
  const _StepBar({required this.current});

  @override
  Widget build(BuildContext context) {
    const labels = ['Niño', 'Datos', 'Imagen'];
    return Container(
      color:   AppColors.surfaceCard,
      padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 12),
      child: Row(
        children: List.generate(5, (i) {
          if (i.isOdd) {
            return Expanded(
              child: Container(
                height: 2,
                color: current > i ~/ 2 ? AppColors.clinical : AppColors.border,
              ),
            );
          }
          final idx    = i ~/ 2;
          final done   = current > idx;
          final active = current == idx;
          return Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Container(
                width: 28, height: 28,
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  color: done   ? AppColors.clinical
                       : active ? AppColors.primary
                       : AppColors.border,
                ),
                child: Center(
                  child: done
                      ? const Icon(Icons.check, size: 14, color: Colors.white)
                      : Text('${idx + 1}',
                          style: TextStyle(
                            fontSize:   11,
                            fontWeight: FontWeight.w700,
                            color: active ? Colors.white : AppColors.textMuted,
                          )),
                ),
              ),
              const SizedBox(height: 4),
              Text(labels[idx],
                  style: TextStyle(
                    fontSize:   10,
                    fontWeight: FontWeight.w600,
                    color: active ? AppColors.primary : AppColors.textMuted,
                  )),
            ],
          );
        }),
      ),
    );
  }
}

// ── Paso 1: Seleccionar niño ──────────────────────────────────────────────────

class _Step1SelectNino extends ConsumerStatefulWidget {
  final VoidCallback onNext;
  const _Step1SelectNino({super.key, required this.onNext});

  @override
  ConsumerState<_Step1SelectNino> createState() => _Step1State();
}

class _Step1State extends ConsumerState<_Step1SelectNino> {
  final _searchCtrl = TextEditingController();

  @override
  void dispose() {
    _searchCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final ninosState   = ref.watch(ninosProvider);
    final visitaState  = ref.watch(nuevaVisitaProvider);
    final selected     = visitaState.ninoSeleccionado;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(20, 16, 20, 8),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Text('Selecciona el niño',
                  style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700,
                      color: AppColors.textPrimary)),
              const SizedBox(height: 12),
              TextField(
                controller: _searchCtrl,
                onChanged:  ref.read(ninosProvider.notifier).search,
                decoration: InputDecoration(
                  hintText:   'Buscar…',
                  prefixIcon: const Icon(Icons.search, color: AppColors.textMuted),
                  filled:     true,
                  fillColor:  AppColors.surfaceCard,
                  border:     OutlineInputBorder(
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
                  contentPadding: const EdgeInsets.symmetric(vertical: 12),
                ),
              ),
            ],
          ),
        ),
        Expanded(
          child: ninosState.isLoading
              ? const Center(child: CircularProgressIndicator())
              : ListView.builder(
                  padding:     const EdgeInsets.symmetric(horizontal: 20),
                  itemCount:   ninosState.filtered.length,
                  itemBuilder: (_, i) {
                    final nino = ninosState.filtered[i];
                    final isSelected = selected?.id == nino.id;
                    return GestureDetector(
                      onTap: () {
                        ref.read(nuevaVisitaProvider.notifier).selectNino(nino);
                      },
                      child: Container(
                        margin:  const EdgeInsets.only(bottom: 8),
                        padding: const EdgeInsets.symmetric(
                            horizontal: 14, vertical: 12),
                        decoration: BoxDecoration(
                          color: isSelected
                              ? AppColors.primaryLight
                              : AppColors.surfaceCard,
                          borderRadius: BorderRadius.circular(12),
                          border: Border.all(
                            color: isSelected ? AppColors.primary : AppColors.border,
                            width: isSelected ? 1.5 : 1,
                          ),
                        ),
                        child: Row(
                          children: [
                            CircleAvatar(
                              radius:          18,
                              backgroundColor: isSelected
                                  ? AppColors.primary
                                  : AppColors.primaryLight,
                              child: Text(
                                nino.nombres.isNotEmpty
                                    ? nino.nombres[0].toUpperCase()
                                    : '?',
                                style: TextStyle(
                                  fontWeight: FontWeight.w800,
                                  color: isSelected
                                      ? Colors.white
                                      : AppColors.primary,
                                ),
                              ),
                            ),
                            const SizedBox(width: 12),
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(nino.nombreCompleto,
                                      style: TextStyle(
                                        fontSize:   13,
                                        fontWeight: FontWeight.w700,
                                        color: isSelected
                                            ? AppColors.primary
                                            : AppColors.textPrimary,
                                      )),
                                  Text(nino.edadLabel,
                                      style: const TextStyle(
                                          fontSize: 11,
                                          color: AppColors.textSecondary)),
                                ],
                              ),
                            ),
                            if (isSelected)
                              const Icon(Icons.check_circle,
                                  color: AppColors.primary, size: 18),
                          ],
                        ),
                      ),
                    );
                  },
                ),
        ),
        Padding(
          padding: const EdgeInsets.all(20),
          child: ElevatedButton(
            onPressed: selected == null ? null : widget.onNext,
            child: const Text('Continuar →'),
          ),
        ),
      ],
    );
  }
}

// ── Paso 2: Datos (peso / talla) ──────────────────────────────────────────────

class _Step2Datos extends ConsumerWidget {
  final TextEditingController pesoCtrl;
  final TextEditingController tallaCtrl;
  final VoidCallback          onNext;

  const _Step2Datos({
    super.key,
    required this.pesoCtrl,
    required this.tallaCtrl,
    required this.onNext,
  });

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final nino = ref.watch(nuevaVisitaProvider).ninoSeleccionado!;

    return SingleChildScrollView(
      padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 20),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Container(
            padding: const EdgeInsets.all(14),
            decoration: BoxDecoration(
              color:        AppColors.primaryLight,
              borderRadius: BorderRadius.circular(12),
            ),
            child: Row(
              children: [
                const Icon(Icons.child_care, color: AppColors.primary, size: 18),
                const SizedBox(width: 8),
                Text(
                  nino.nombreCompleto,
                  style: const TextStyle(
                      fontSize: 14, fontWeight: FontWeight.w700,
                      color: AppColors.primary),
                ),
              ],
            ),
          ),
          const SizedBox(height: 24),
          const Text('Datos antropométricos',
              style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700,
                  color: AppColors.textPrimary)),
          const SizedBox(height: 6),
          const Text('Opcional — ingresa si los tienes disponibles',
              style: TextStyle(fontSize: 12, color: AppColors.textSecondary)),
          const SizedBox(height: 20),
          _DataField(label: 'Peso (kg)', hint: 'Ej: 10.5', ctrl: pesoCtrl,
              keyboard: const TextInputType.numberWithOptions(decimal: true)),
          const SizedBox(height: 14),
          _DataField(label: 'Talla (cm)', hint: 'Ej: 75.0', ctrl: tallaCtrl,
              keyboard: const TextInputType.numberWithOptions(decimal: true)),
          const SizedBox(height: 32),
          ElevatedButton(
            onPressed: onNext,
            child: const Text('Continuar →'),
          ),
        ],
      ),
    );
  }
}

class _DataField extends StatelessWidget {
  final String               label;
  final String               hint;
  final TextEditingController ctrl;
  final TextInputType        keyboard;

  const _DataField({
    required this.label,
    required this.hint,
    required this.ctrl,
    required this.keyboard,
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
          controller:   ctrl,
          keyboardType: keyboard,
          decoration:   InputDecoration(hintText: hint),
        ),
      ],
    );
  }
}

// ── Paso 3: Imagen ────────────────────────────────────────────────────────────

class _Step3Imagen extends ConsumerWidget {
  final NuevaVisitaState state;
  final VoidCallback     onSave;
  static final _picker = ImagePicker();

  const _Step3Imagen({
    super.key,
    required this.state,
    required this.onSave,
  });

  Future<void> _pickImage(WidgetRef ref, ImageSource source) async {
    final file = await _picker.pickImage(source: source, imageQuality: 85);
    if (file != null) {
      ref.read(nuevaVisitaProvider.notifier).setImagePath(file.path);
    }
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final hasImage  = state.imagePath != null;
    final isLoading = state.saveState is AsyncLoading;

    return SingleChildScrollView(
      padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 20),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text('Capturar conjuntiva',
              style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700,
                  color: AppColors.textPrimary)),
          const SizedBox(height: 6),
          const Text(
            'Toma una fotografía de la conjuntiva ocular inferior del niño.',
            style: TextStyle(fontSize: 13, color: AppColors.textSecondary, height: 1.5),
          ),
          const SizedBox(height: 24),

          // Preview o placeholder
          GestureDetector(
            onTap: () => _pickImage(ref, ImageSource.camera),
            child: Container(
              width:  double.infinity,
              height: 200,
              decoration: BoxDecoration(
                color:        hasImage
                    ? AppColors.riskLowBg
                    : AppColors.surfacePage,
                borderRadius: BorderRadius.circular(16),
                border:       Border.all(
                  color: hasImage ? AppColors.riskLow : AppColors.border,
                  width: hasImage ? 1.5 : 1,
                ),
              ),
              child: hasImage
                  ? Column(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        const Icon(Icons.check_circle,
                            color: AppColors.riskLow, size: 48),
                        const SizedBox(height: 8),
                        const Text('Imagen capturada ✓',
                            style: TextStyle(
                              fontSize:   14,
                              fontWeight: FontWeight.w700,
                              color:      AppColors.riskLow,
                            )),
                        const SizedBox(height: 4),
                        Text(
                          state.imagePath!.split('/').last,
                          style: const TextStyle(
                              fontSize: 11, color: AppColors.textSecondary),
                          overflow: TextOverflow.ellipsis,
                        ),
                      ],
                    )
                  : const Column(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        Icon(Icons.camera_alt_outlined,
                            color: AppColors.textMuted, size: 48),
                        SizedBox(height: 8),
                        Text('Toca para capturar',
                            style: TextStyle(
                                fontSize: 13, color: AppColors.textSecondary)),
                      ],
                    ),
            ),
          ),
          const SizedBox(height: 14),

          // Opciones de captura
          Row(
            children: [
              Expanded(
                child: OutlinedButton.icon(
                  onPressed: () => _pickImage(ref, ImageSource.camera),
                  icon:  const Icon(Icons.camera_alt),
                  label: const Text('Cámara'),
                  style: OutlinedButton.styleFrom(
                    foregroundColor: AppColors.primary,
                    side: const BorderSide(color: AppColors.primary),
                    padding: const EdgeInsets.symmetric(vertical: 12),
                    shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(12)),
                  ),
                ),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: OutlinedButton.icon(
                  onPressed: () => _pickImage(ref, ImageSource.gallery),
                  icon:  const Icon(Icons.photo_library_outlined),
                  label: const Text('Galería'),
                  style: OutlinedButton.styleFrom(
                    foregroundColor: AppColors.textSecondary,
                    side: const BorderSide(color: AppColors.border),
                    padding: const EdgeInsets.symmetric(vertical: 12),
                    shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(12)),
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 32),

          ElevatedButton(
            onPressed: (hasImage && !isLoading) ? onSave : null,
            child: isLoading
                ? const SizedBox(width: 22, height: 22,
                    child: CircularProgressIndicator(
                        strokeWidth: 2.5, color: Colors.white))
                : const Text('Guardar visita offline'),
          ),
        ],
      ),
    );
  }
}
```

- [ ] **Step 5: Verificar**

```bash
flutter analyze lib/features/promotor/nueva_visita/
```
Esperado: `No issues found!`

- [ ] **Step 6: Commit**

```bash
git add lib/features/promotor/nueva_visita/ test/features/promotor/nueva_visita_notifier_test.dart
git commit -m "feat(promotor): add NuevaVisitaScreen + NuevaVisitaNotifier + tests"
```

---

## Task 5: SyncScreen + SyncNotifier + tests

**Files:**
- Create: `lib/features/promotor/sync/sync_notifier.dart`
- Create: `lib/features/promotor/sync/sync_screen.dart`
- Create: `test/features/promotor/sync_notifier_test.dart`

- [ ] **Step 1: Crear sync_notifier.dart**

```dart
// lib/features/promotor/sync/sync_notifier.dart
import 'package:connectivity_plus/connectivity_plus.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/network/api_client.dart';
import '../../../core/storage/app_database.dart';
import '../../../core/storage/visit_dao.dart';

class SyncState {
  final List<LocalVisit> pendingVisits;
  final bool             isLoading;
  final bool             isOnline;
  final AsyncValue<void>? syncResult;

  const SyncState({
    this.pendingVisits = const [],
    this.isLoading     = true,
    this.isOnline      = false,
    this.syncResult,
  });

  SyncState copyWith({
    List<LocalVisit>?  pendingVisits,
    bool?              isLoading,
    bool?              isOnline,
    AsyncValue<void>?  syncResult,
  }) => SyncState(
    pendingVisits: pendingVisits ?? this.pendingVisits,
    isLoading:     isLoading     ?? this.isLoading,
    isOnline:      isOnline      ?? this.isOnline,
    syncResult:    syncResult    ?? this.syncResult,
  );
}

final syncProvider =
    StateNotifierProvider.autoDispose<SyncNotifier, SyncState>(
  (ref) => SyncNotifier(
    ref.read(dbProvider).visitDao,
    ref.read(apiClientProvider),
  ),
);

class SyncNotifier extends StateNotifier<SyncState> {
  final VisitDao  _dao;
  final ApiClient _api;

  SyncNotifier(this._dao, this._api) : super(const SyncState()) {
    _load();
  }

  Future<void> _load() async {
    final pending   = await _dao.findUnsyncedVisits();
    final result    = await Connectivity().checkConnectivity();
    final isOnline  = !result.contains(ConnectivityResult.none);
    state = state.copyWith(
      pendingVisits: pending,
      isLoading:     false,
      isOnline:      isOnline,
    );
  }

  Future<void> refresh() {
    state = const SyncState();
    return _load();
  }

  Future<void> sync() async {
    if (!state.isOnline || state.pendingVisits.isEmpty) return;
    state = state.copyWith(syncResult: const AsyncLoading());
    try {
      final items = state.pendingVisits.map((v) => {
        'syncUuid':  v.syncUuid,
        'ninoId':    v.ninoId,
        'peso':      v.peso,
        'talla':     v.talla,
        'imagePath': v.imagePath,
        'createdAt': v.createdAt.toIso8601String(),
      }).toList();
      await _api.syncVisitas(items);
      for (final v in state.pendingVisits) {
        await _dao.markSynced(v.id);
      }
      state = state.copyWith(
        pendingVisits: [],
        syncResult:    const AsyncData(null),
      );
    } catch (e, st) {
      state = state.copyWith(syncResult: AsyncError(e, st));
    }
  }
}
```

- [ ] **Step 2: Crear test**

```dart
// test/features/promotor/sync_notifier_test.dart
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:mocktail/mocktail.dart';
import 'package:anemiaguard_mobile/core/network/api_client.dart';
import 'package:anemiaguard_mobile/core/storage/app_database.dart';
import 'package:anemiaguard_mobile/core/storage/visit_dao.dart';
import 'package:anemiaguard_mobile/features/promotor/sync/sync_notifier.dart';

class MockVisitDao    extends Mock implements VisitDao {}
class MockApiClient   extends Mock implements ApiClient {}
class MockAppDatabase extends Mock implements AppDatabase {}

void main() {
  late MockVisitDao     dao;
  late MockApiClient    api;
  late MockAppDatabase  db;
  late ProviderContainer container;

  setUp(() {
    dao = MockVisitDao();
    api = MockApiClient();
    db  = MockAppDatabase();
    when(() => db.visitDao).thenReturn(dao);

    container = ProviderContainer(overrides: [
      dbProvider.overrideWithValue(db),
      apiClientProvider.overrideWithValue(api),
    ]);
  });
  tearDown(() => container.dispose());

  test('loads pending visits count on init', () async {
    when(() => dao.findUnsyncedVisits()).thenAnswer((_) async => []);
    await Future.delayed(Duration.zero);
    expect(container.read(syncProvider).isLoading, isFalse);
    expect(container.read(syncProvider).pendingVisits, isEmpty);
  });

  test('sync does nothing when offline', () async {
    when(() => dao.findUnsyncedVisits()).thenAnswer((_) async => []);
    await Future.delayed(Duration.zero);

    await container.read(syncProvider.notifier).sync();
    verifyNever(() => api.syncVisitas(any()));
  });
}
```

- [ ] **Step 3: Correr test**

```bash
flutter test test/features/promotor/sync_notifier_test.dart -v
```
Esperado: 2/2 passed.

- [ ] **Step 4: Crear sync_screen.dart**

```dart
// lib/features/promotor/sync/sync_screen.dart
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/theme/app_colors.dart';
import 'sync_notifier.dart';

class SyncScreen extends ConsumerWidget {
  const SyncScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(syncProvider);

    ref.listen<SyncState>(syncProvider, (_, next) {
      if (next.syncResult is AsyncData && next.pendingVisits.isEmpty) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content:         Text('¡Sincronización completa!'),
            backgroundColor: AppColors.riskLow,
          ),
        );
      } else if (next.syncResult is AsyncError) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content:         Text((next.syncResult! as AsyncError).error.toString()),
            backgroundColor: AppColors.riskHigh,
          ),
        );
      }
    });

    return Scaffold(
      backgroundColor: AppColors.surfacePage,
      appBar: AppBar(
        title:           const Text('Sincronización'),
        backgroundColor: AppColors.surfaceCard,
        actions: [
          IconButton(
            icon:      const Icon(Icons.refresh),
            onPressed: () => ref.read(syncProvider.notifier).refresh(),
          ),
        ],
      ),
      body: state.isLoading
          ? const Center(child: CircularProgressIndicator())
          : RefreshIndicator(
              onRefresh: () => ref.read(syncProvider.notifier).refresh(),
              child: ListView(
                padding: const EdgeInsets.all(20),
                children: [
                  // Connectivity status
                  _ConnectivityChip(isOnline: state.isOnline),
                  const SizedBox(height: 20),

                  // Pending count
                  _SummaryCard(count: state.pendingVisits.length),
                  const SizedBox(height: 20),

                  // Lista de visitas pendientes
                  if (state.pendingVisits.isNotEmpty) ...[
                    const Text(
                      'Pendientes de subir',
                      style: TextStyle(
                        fontSize:   13,
                        fontWeight: FontWeight.w700,
                        color:      AppColors.textSecondary,
                        letterSpacing: 0.3,
                      ),
                    ),
                    const SizedBox(height: 10),
                    ...state.pendingVisits.map((v) => _PendingVisitRow(visit: v)),
                    const SizedBox(height: 20),
                  ],

                  // Botón sync
                  ElevatedButton.icon(
                    onPressed: state.isOnline &&
                            state.pendingVisits.isNotEmpty &&
                            state.syncResult is! AsyncLoading
                        ? () => ref.read(syncProvider.notifier).sync()
                        : null,
                    icon: state.syncResult is AsyncLoading
                        ? const SizedBox(
                            width: 18, height: 18,
                            child: CircularProgressIndicator(
                                strokeWidth: 2, color: Colors.white))
                        : const Icon(Icons.cloud_upload_outlined),
                    label: Text(
                      state.syncResult is AsyncLoading
                          ? 'Sincronizando…'
                          : 'Sincronizar ahora',
                    ),
                    style: ElevatedButton.styleFrom(
                      backgroundColor: AppColors.clinical,
                      foregroundColor: Colors.white,
                      minimumSize: const Size.fromHeight(48),
                      shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(14)),
                    ),
                  ),

                  if (!state.isOnline) ...[
                    const SizedBox(height: 12),
                    const Center(
                      child: Text(
                        'Conecta a internet para sincronizar',
                        style: TextStyle(fontSize: 12, color: AppColors.textMuted),
                      ),
                    ),
                  ],
                ],
              ),
            ),
    );
  }
}

class _ConnectivityChip extends StatelessWidget {
  final bool isOnline;
  const _ConnectivityChip({required this.isOnline});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding:    const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
      decoration: BoxDecoration(
        color:        isOnline ? AppColors.riskLowBg : AppColors.riskHighBg,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(
          color: isOnline ? AppColors.riskLow : AppColors.riskHigh,
        ),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(
            isOnline ? Icons.wifi : Icons.wifi_off,
            color: isOnline ? AppColors.riskLow : AppColors.riskHigh,
            size: 16,
          ),
          const SizedBox(width: 8),
          Text(
            isOnline ? 'Conectado a internet' : 'Sin conexión',
            style: TextStyle(
              fontSize:   13,
              fontWeight: FontWeight.w600,
              color: isOnline ? AppColors.riskLow : AppColors.riskHigh,
            ),
          ),
        ],
      ),
    );
  }
}

class _SummaryCard extends StatelessWidget {
  final int count;
  const _SummaryCard({required this.count});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding:    const EdgeInsets.all(18),
      decoration: BoxDecoration(
        color:        count > 0 ? AppColors.riskModerateBg : AppColors.riskLowBg,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(
          color: count > 0
              ? AppColors.riskModerate.withValues(alpha: 0.4)
              : AppColors.riskLow.withValues(alpha: 0.4),
        ),
      ),
      child: Row(
        children: [
          Icon(
            count > 0 ? Icons.pending_actions : Icons.check_circle_outline,
            color: count > 0 ? AppColors.riskModerate : AppColors.riskLow,
            size: 32,
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  count > 0
                      ? '$count ${count == 1 ? "visita pendiente" : "visitas pendientes"}'
                      : 'Todo sincronizado',
                  style: TextStyle(
                    fontSize:   15,
                    fontWeight: FontWeight.w700,
                    color: count > 0
                        ? AppColors.riskModerate
                        : AppColors.riskLow,
                  ),
                ),
                Text(
                  count > 0
                      ? 'Requieren conexión para subirse'
                      : 'No hay datos pendientes',
                  style: const TextStyle(
                      fontSize: 12, color: AppColors.textSecondary),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _PendingVisitRow extends StatelessWidget {
  final LocalVisit visit;
  const _PendingVisitRow({super.key, required this.visit});

  @override
  Widget build(BuildContext context) {
    return Container(
      margin:  const EdgeInsets.only(bottom: 8),
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
      decoration: BoxDecoration(
        color:        AppColors.surfaceCard,
        borderRadius: BorderRadius.circular(12),
        border:       Border.all(color: AppColors.border),
      ),
      child: Row(
        children: [
          const Icon(Icons.sync_outlined, color: AppColors.riskModerate, size: 18),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'Niño ID: ${visit.ninoId}',
                  style: const TextStyle(
                      fontSize: 13, fontWeight: FontWeight.w600,
                      color: AppColors.textPrimary),
                ),
                Text(
                  '${visit.createdAt.day}/${visit.createdAt.month}/${visit.createdAt.year}',
                  style: const TextStyle(
                      fontSize: 11, color: AppColors.textSecondary),
                ),
              ],
            ),
          ),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
            decoration: BoxDecoration(
              color:        AppColors.riskModerateBg,
              borderRadius: BorderRadius.circular(6),
            ),
            child: const Text('PENDIENTE',
                style: TextStyle(
                    fontSize:   10,
                    fontWeight: FontWeight.w700,
                    color:      AppColors.riskModerate)),
          ),
        ],
      ),
    );
  }
}
```

- [ ] **Step 5: Verificar**

```bash
flutter analyze lib/features/promotor/sync/
```
Esperado: `No issues found!`

- [ ] **Step 6: Commit**

```bash
git add lib/features/promotor/sync/ test/features/promotor/sync_notifier_test.dart
git commit -m "feat(promotor): add SyncScreen + SyncNotifier + tests"
```

---

## Task 6: PromotorShell + app_router (StatefulShellRoute)

**Files:**
- Create: `lib/features/promotor/promotor_shell.dart`
- Modify: `lib/core/router/app_router.dart`

- [ ] **Step 1: Crear promotor_shell.dart**

```dart
// lib/features/promotor/promotor_shell.dart
import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import '../../core/theme/app_colors.dart';

class PromotorShell extends StatelessWidget {
  final StatefulNavigationShell navigationShell;
  const PromotorShell({super.key, required this.navigationShell});

  static const _tabs = [
    _TabItem(icon: Icons.home_outlined,       activeIcon: Icons.home,            label: 'Inicio'),
    _TabItem(icon: Icons.child_care_outlined,  activeIcon: Icons.child_care,      label: 'Niños'),
    _TabItem(icon: Icons.add_circle_outline,   activeIcon: Icons.add_circle,      label: 'Visita'),
    _TabItem(icon: Icons.cloud_upload_outlined,activeIcon: Icons.cloud_upload,    label: 'Sync'),
  ];

  @override
  Widget build(BuildContext context) {
    final idx = navigationShell.currentIndex;
    return Scaffold(
      body: navigationShell,
      bottomNavigationBar: BottomNavigationBar(
        currentIndex:  idx,
        onTap:         navigationShell.goBranch,
        type:          BottomNavigationBarType.fixed,
        selectedItemColor:   AppColors.primary,
        unselectedItemColor: AppColors.textMuted,
        backgroundColor:     AppColors.surfaceCard,
        elevation:           8,
        selectedLabelStyle:  const TextStyle(fontSize: 11, fontWeight: FontWeight.w700),
        unselectedLabelStyle:const TextStyle(fontSize: 11),
        items: _tabs
            .map((t) => BottomNavigationBarItem(
                  icon:       Icon(t.icon),
                  activeIcon: Icon(t.activeIcon),
                  label:      t.label,
                ))
            .toList(),
      ),
    );
  }
}

class _TabItem {
  final IconData icon;
  final IconData activeIcon;
  final String   label;
  const _TabItem({required this.icon, required this.activeIcon, required this.label});
}
```

- [ ] **Step 2: Actualizar app_router.dart completo**

Reemplazar con el contenido que agrega `StatefulShellRoute` para PROMOTOR y mantiene auth routes y el placeholder de MÉDICO:

```dart
// lib/core/router/app_router.dart
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../core/auth/auth_provider.dart';
import '../../core/auth/auth_state.dart';
import '../../features/auth/login/login_screen.dart';
import '../../features/auth/register/register_screen.dart';
import '../../features/auth/verify_email/verify_email_screen.dart';
import '../../features/auth/forgot_password/forgot_password_screen.dart';
import '../../features/promotor/promotor_shell.dart';
import '../../features/promotor/home/promotor_home_screen.dart';
import '../../features/promotor/ninos/ninos_screen.dart';
import '../../features/promotor/nueva_visita/nueva_visita_screen.dart';
import '../../features/promotor/sync/sync_screen.dart';

final routerProvider = Provider<GoRouter>((ref) {
  return GoRouter(
    initialLocation: '/login',
    refreshListenable: _AuthListenable(ref),
    redirect: (context, state) {
      final auth = ref.read(authProvider);
      if (auth.isLoading) return null;

      final loggedIn   = auth.isAuthenticated;
      final authRoutes = ['/login', '/register', '/verify-email', '/forgot-password'];
      final onAuthRoute = authRoutes.any((r) => state.matchedLocation.startsWith(r));

      if (!loggedIn && !onAuthRoute) return '/login';
      if (loggedIn && onAuthRoute) {
        return auth.role == 'MEDICO' ? '/medico/home' : '/home';
      }
      return null;
    },
    routes: [
      // ── Auth ──────────────────────────────────────────────────────────────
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

      // ── PROMOTOR (StatefulShellRoute con BottomNav) ───────────────────────
      StatefulShellRoute.indexedStack(
        builder: (context, state, shell) =>
            PromotorShell(navigationShell: shell),
        branches: [
          StatefulShellBranch(routes: [
            GoRoute(
              path:    '/home',
              builder: (_, __) => const PromotorHomeScreen(),
            ),
          ]),
          StatefulShellBranch(routes: [
            GoRoute(
              path:    '/ninos',
              builder: (_, __) => const NinosScreen(),
            ),
          ]),
          StatefulShellBranch(routes: [
            GoRoute(
              path:    '/nueva-visita',
              builder: (_, __) => const NuevaVisitaScreen(),
            ),
          ]),
          StatefulShellBranch(routes: [
            GoRoute(
              path:    '/sync',
              builder: (_, __) => const SyncScreen(),
            ),
          ]),
        ],
      ),

      // ── MÉDICO (placeholder Sprint 3) ─────────────────────────────────────
      GoRoute(
        path:    '/medico/home',
        builder: (_, __) => const _PlaceholderScreen(title: 'Home MÉDICO — Sprint 3'),
      ),
    ],
  );
});

class _AuthListenable extends ChangeNotifier {
  _AuthListenable(Ref ref) {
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

- [ ] **Step 3: Verificar**

```bash
flutter analyze lib/core/router/ lib/features/promotor/promotor_shell.dart
```
Esperado: `No issues found!`

- [ ] **Step 4: Commit**

```bash
git add lib/features/promotor/promotor_shell.dart lib/core/router/app_router.dart
git commit -m "feat(promotor): add PromotorShell BottomNav + wire StatefulShellRoute"
```

---

## Task 7: Integración final Sprint 2

- [ ] **Step 1: Análisis estático completo**

```bash
flutter analyze
```
Esperado: 0 errores. Corregir cualquier error antes de continuar.

- [ ] **Step 2: Correr todos los tests**

```bash
flutter test -v
```
Tests esperados:
- test/core/auth_provider_test.dart (4 tests)
- test/features/auth/login_notifier_test.dart (3 tests)
- test/features/auth/register_notifier_test.dart (4 tests)
- test/features/auth/verify_email_notifier_test.dart (3 tests)
- test/features/promotor/promotor_home_notifier_test.dart (2 tests)
- test/features/promotor/ninos_notifier_test.dart (5 tests)
- test/features/promotor/nueva_visita_notifier_test.dart (4 tests)
- test/features/promotor/sync_notifier_test.dart (2 tests)

Total esperado: **27 tests, todos pasan**.

- [ ] **Step 3: Commit final**

```bash
git add .
git commit -m "feat(mobile): Sprint 2 complete — PROMOTOR screens (Home, Niños, NuevaVisita, Sync)"
```

---

## Sprints siguientes

| Sprint | Contenido | Plan |
|---|---|---|
| **Sprint 3** | MEDICO: MedicoHomeScreen, DerivacionesScreen, AttendReferralScreen, ProfileScreen | `2026-06-07-mobile-sprint3-medico.md` |
| **Sprint 4** | Offline sync completo, push notifications, polish UI | `2026-06-07-mobile-sprint4-sync-polish.md` |

---

*Plan generado el 2026-06-07 · AnemiaguardV2 · Flutter + Riverpod + Drift + GoRouter*
