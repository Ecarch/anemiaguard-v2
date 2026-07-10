# AnemiaguardV2 Mobile — Sprint 3: Pantallas MÉDICO

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Flujo completo del MÉDICO — Home con contador de derivaciones pendientes, lista de derivaciones con filtro de estado, formulario para atender derivaciones, y pantalla de perfil con logout.

**Architecture:** Mismos patrones del Sprint 2 (`StateNotifierProvider.autoDispose`, GoRouter 14, Riverpod 2.5). El MÉDICO tiene su propio `StatefulShellRoute.indexedStack` con 3 tabs (Home, Derivaciones, Perfil). `AtenderScreen` es una ruta full-screen fuera del shell (sin BottomNav) en `/medico/atender/:id`. No hay DB local — todo el flujo MÉDICO es online-only vía `ApiClient`.

**Tech Stack:** Flutter 3.x · Riverpod 2.5 · GoRouter 14 · Dio 5 · mocktail (tests)

---

## Estructura de archivos (Sprint 3)

```
lib/
  features/medico/
    medico_shell.dart              ← BottomNav 3 tabs: Home, Derivaciones, Perfil
    models/
      derivacion_model.dart        ← Value object desde JSON API
    home/
      medico_home_screen.dart      ← Dashboard: pending count + acción rápida
      medico_home_notifier.dart    ← pendingCount via getDerivaciones('PENDIENTE')
    derivaciones/
      derivaciones_screen.dart     ← Lista + filtro PENDIENTE/ATENDIDA + pull-to-refresh
      derivaciones_notifier.dart   ← loads + filterByStatus(status) + refresh
      derivacion_card.dart         ← Card reutilizable
    atender/
      atender_screen.dart          ← Full-screen: centroSalud input + submit
      atender_notifier.dart        ← atenderDerivacion(id, centroSalud)
    perfil/
      perfil_screen.dart           ← userId, role chip, logout button
  core/router/
    app_router.dart                ← MODIFICAR: StatefulShellRoute MÉDICO + ruta /medico/atender/:id

test/features/medico/
  medico_home_notifier_test.dart   ← 2 tests
  derivaciones_notifier_test.dart  ← 4 tests
  atender_notifier_test.dart       ← 3 tests
```

---

## Task 1: DerivacionModel — domain value object

**Files:**
- Create: `lib/features/medico/models/derivacion_model.dart`

- [ ] **Step 1: Crear derivacion_model.dart**

```dart
// lib/features/medico/models/derivacion_model.dart
class DerivacionModel {
  final String  id;
  final String  ninoId;
  final String  ninoNombre;
  final String  status;          // 'PENDIENTE' | 'ATENDIDA'
  final String? centroSalud;
  final String? fechaDerivacion;

  const DerivacionModel({
    required this.id,
    required this.ninoId,
    required this.ninoNombre,
    required this.status,
    this.centroSalud,
    this.fechaDerivacion,
  });

  factory DerivacionModel.fromJson(Map<String, dynamic> json) => DerivacionModel(
    id:              json['id']              as String,
    ninoId:          (json['ninoId']         as String?) ?? '',
    ninoNombre:      (json['ninoNombre']     as String?) ??
                     (json['nino']           as String?) ?? '',
    status:          (json['status']         as String?) ?? 'PENDIENTE',
    centroSalud:     json['centroSalud']     as String?,
    fechaDerivacion: json['fechaDerivacion'] as String?,
  );

  bool get isPendiente => status == 'PENDIENTE';
}
```

- [ ] **Step 2: Verificar**

```bash
flutter analyze lib/features/medico/models/
```
Esperado: `No issues found!`

---

## Task 2: MedicoHomeScreen + MedicoHomeNotifier + tests

**Files:**
- Create: `lib/features/medico/home/medico_home_notifier.dart`
- Create: `lib/features/medico/home/medico_home_screen.dart`
- Create: `test/features/medico/medico_home_notifier_test.dart`

- [ ] **Step 1: Crear medico_home_notifier.dart**

```dart
// lib/features/medico/home/medico_home_notifier.dart
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/network/api_client.dart';

class MedicoHomeState {
  final int  pendingCount;
  final bool isLoading;

  const MedicoHomeState({
    this.pendingCount = 0,
    this.isLoading    = true,
  });

  MedicoHomeState copyWith({int? pendingCount, bool? isLoading}) =>
      MedicoHomeState(
        pendingCount: pendingCount ?? this.pendingCount,
        isLoading:    isLoading    ?? this.isLoading,
      );
}

final medicoHomeProvider =
    StateNotifierProvider.autoDispose<MedicoHomeNotifier, MedicoHomeState>(
  (ref) => MedicoHomeNotifier(ref.read(apiClientProvider)),
);

class MedicoHomeNotifier extends StateNotifier<MedicoHomeState> {
  final ApiClient _api;

  MedicoHomeNotifier(this._api) : super(const MedicoHomeState()) {
    _load();
  }

  Future<void> _load() async {
    try {
      final list = await _api.getDerivaciones(status: 'PENDIENTE');
      state = state.copyWith(pendingCount: list.length, isLoading: false);
    } catch (_) {
      state = state.copyWith(pendingCount: 0, isLoading: false);
    }
  }

  Future<void> refresh() => _load();
}
```

- [ ] **Step 2: Crear test**

Crear directorio `test/features/medico/` si no existe.

```dart
// test/features/medico/medico_home_notifier_test.dart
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
```

- [ ] **Step 3: Correr test**

```bash
flutter test test/features/medico/medico_home_notifier_test.dart -v
```
Esperado: 2/2 passed.

- [ ] **Step 4: Crear medico_home_screen.dart**

```dart
// lib/features/medico/home/medico_home_screen.dart
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../../core/auth/auth_provider.dart';
import '../../../core/theme/app_colors.dart';
import 'medico_home_notifier.dart';

class MedicoHomeScreen extends ConsumerWidget {
  const MedicoHomeScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state    = ref.watch(medicoHomeProvider);
    final userName = ref.watch(authProvider).userId ?? 'Médico';

    return Scaffold(
      backgroundColor: AppColors.surfacePage,
      body: SafeArea(
        child: RefreshIndicator(
          onRefresh: () => ref.read(medicoHomeProvider.notifier).refresh(),
          child: ListView(
            padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 16),
            children: [
              _GreetingCard(userName: userName),
              const SizedBox(height: 20),
              if (state.isLoading)
                const Center(
                  child: Padding(
                    padding: EdgeInsets.all(16),
                    child: CircularProgressIndicator(),
                  ),
                )
              else
                _StatCard(
                  icon:  Icons.assignment_outlined,
                  color: state.pendingCount > 0
                      ? AppColors.riskModerate
                      : AppColors.riskLow,
                  bg: state.pendingCount > 0
                      ? AppColors.riskModerateBg
                      : AppColors.riskLowBg,
                  label: 'Derivaciones pendientes',
                  value: '${state.pendingCount}',
                ),
              const SizedBox(height: 24),
              const Text(
                'Acciones rápidas',
                style: TextStyle(
                  fontSize:      13,
                  fontWeight:    FontWeight.w700,
                  color:         AppColors.textSecondary,
                  letterSpacing: 0.4,
                ),
              ),
              const SizedBox(height: 12),
              _ActionCard(
                icon:     Icons.medical_services_outlined,
                title:    'Ver derivaciones',
                subtitle: 'Revisar y atender derivaciones',
                color:    AppColors.clinical,
                onTap:    () => context.go('/medico/derivaciones'),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _GreetingCard extends StatelessWidget {
  final String userName;
  const _GreetingCard({required this.userName});

  @override
  Widget build(BuildContext context) {
    final hour     = DateTime.now().hour;
    final greeting = hour < 12
        ? 'Buenos días'
        : hour < 18
            ? 'Buenas tardes'
            : 'Buenas noches';
    return Container(
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(
        gradient: const LinearGradient(
          begin:  Alignment.topLeft,
          end:    Alignment.bottomRight,
          colors: [AppColors.clinical, AppColors.accent],
        ),
        borderRadius: BorderRadius.circular(20),
      ),
      child: Row(
        children: [
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text('$greeting,',
                    style: const TextStyle(
                        fontSize:   14,
                        color:      Colors.white70,
                        fontWeight: FontWeight.w500)),
                const SizedBox(height: 2),
                Text(userName,
                    style: const TextStyle(
                        fontSize:    20,
                        fontWeight:  FontWeight.w800,
                        color:       Colors.white,
                        letterSpacing: -0.3)),
                const SizedBox(height: 6),
                const Text('Sistema de derivaciones por anemia',
                    style: TextStyle(fontSize: 12, color: Colors.white60)),
              ],
            ),
          ),
          Container(
            width:  52,
            height: 52,
            decoration: BoxDecoration(
              color:        Colors.white.withValues(alpha: 0.15),
              borderRadius: BorderRadius.circular(14),
            ),
            child: const Icon(Icons.local_hospital_outlined,
                color: Colors.white, size: 26),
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
      padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 16),
      decoration: BoxDecoration(
        color:        bg,
        borderRadius: BorderRadius.circular(16),
        border:       Border.all(color: color.withValues(alpha: 0.25)),
      ),
      child: Row(
        children: [
          Container(
            width:  40,
            height: 40,
            decoration: BoxDecoration(
              color:        color.withValues(alpha: 0.12),
              borderRadius: BorderRadius.circular(10),
            ),
            child: Icon(icon, color: color, size: 20),
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Text(label,
                style: TextStyle(
                    fontSize:   13,
                    color:      color,
                    fontWeight: FontWeight.w600)),
          ),
          Text(value,
              style: TextStyle(
                  fontSize:   28,
                  fontWeight: FontWeight.w800,
                  color:      color)),
        ],
      ),
    );
  }
}

class _ActionCard extends StatelessWidget {
  final IconData     icon;
  final String       title;
  final String       subtitle;
  final Color        color;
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
              width:  42,
              height: 42,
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
                          fontSize:   14,
                          fontWeight: FontWeight.w700,
                          color:      AppColors.textPrimary)),
                  const SizedBox(height: 2),
                  Text(subtitle,
                      style: const TextStyle(
                          fontSize: 12, color: AppColors.textSecondary)),
                ],
              ),
            ),
            const Icon(Icons.chevron_right,
                color: AppColors.textMuted, size: 18),
          ],
        ),
      ),
    );
  }
}
```

- [ ] **Step 5: Verificar**

```bash
flutter analyze lib/features/medico/home/
```
Esperado: `No issues found!`

---

## Task 3: DerivacionesScreen + DerivacionesNotifier + DerivacionCard + tests

**Files:**
- Create: `lib/features/medico/derivaciones/derivaciones_notifier.dart`
- Create: `lib/features/medico/derivaciones/derivacion_card.dart`
- Create: `lib/features/medico/derivaciones/derivaciones_screen.dart`
- Create: `test/features/medico/derivaciones_notifier_test.dart`

- [ ] **Step 1: Crear derivaciones_notifier.dart**

```dart
// lib/features/medico/derivaciones/derivaciones_notifier.dart
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/network/api_client.dart';
import '../models/derivacion_model.dart';

class DerivacionesState {
  final List<DerivacionModel> derivaciones;
  final String                currentStatus;
  final bool                  isLoading;
  final String?               error;

  const DerivacionesState({
    this.derivaciones   = const [],
    this.currentStatus  = 'PENDIENTE',
    this.isLoading      = true,
    this.error,
  });

  DerivacionesState copyWith({
    List<DerivacionModel>? derivaciones,
    String?                currentStatus,
    bool?                  isLoading,
    String?                error,
    bool                   clearError = false,
  }) =>
      DerivacionesState(
        derivaciones:  derivaciones  ?? this.derivaciones,
        currentStatus: currentStatus ?? this.currentStatus,
        isLoading:     isLoading     ?? this.isLoading,
        error:         clearError ? null : (error ?? this.error),
      );
}

final derivacionesProvider =
    StateNotifierProvider.autoDispose<DerivacionesNotifier, DerivacionesState>(
  (ref) => DerivacionesNotifier(ref.read(apiClientProvider)),
);

class DerivacionesNotifier extends StateNotifier<DerivacionesState> {
  final ApiClient _api;

  DerivacionesNotifier(this._api) : super(const DerivacionesState()) {
    _load('PENDIENTE');
  }

  Future<void> _load(String status) async {
    state = state.copyWith(
        isLoading: true, currentStatus: status, clearError: true);
    try {
      final data = await _api.getDerivaciones(status: status);
      final list = data
          .map((e) => DerivacionModel.fromJson(e as Map<String, dynamic>))
          .toList();
      state = state.copyWith(derivaciones: list, isLoading: false);
    } catch (_) {
      state = state.copyWith(
        isLoading: false,
        error:     'No se pudo cargar las derivaciones.',
      );
    }
  }

  Future<void> filterByStatus(String status) => _load(status);

  Future<void> refresh() => _load(state.currentStatus);
}
```

- [ ] **Step 2: Crear test**

```dart
// test/features/medico/derivaciones_notifier_test.dart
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
  {'id': 'd3', 'ninoId': 'n3', 'ninoNombre': 'Rosa Rios', 'status': 'ATENDIDA',
   'centroSalud': 'CS San Juan'},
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
```

- [ ] **Step 3: Correr test**

```bash
flutter test test/features/medico/derivaciones_notifier_test.dart -v
```
Esperado: 4/4 passed.

- [ ] **Step 4: Crear derivacion_card.dart**

```dart
// lib/features/medico/derivaciones/derivacion_card.dart
import 'package:flutter/material.dart';
import '../../../core/theme/app_colors.dart';
import '../models/derivacion_model.dart';

class DerivacionCard extends StatelessWidget {
  final DerivacionModel derivacion;
  final VoidCallback?   onAtender;

  const DerivacionCard({super.key, required this.derivacion, this.onAtender});

  @override
  Widget build(BuildContext context) {
    final isPendiente = derivacion.isPendiente;
    final statusColor = isPendiente ? AppColors.riskModerate : AppColors.riskLow;
    final statusBg    = isPendiente ? AppColors.riskModerateBg : AppColors.riskLowBg;

    return Container(
      margin:  const EdgeInsets.only(bottom: 10),
      padding: const EdgeInsets.all(16),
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
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              CircleAvatar(
                radius:          20,
                backgroundColor: AppColors.clinicalLight,
                child: Text(
                  derivacion.ninoNombre.isNotEmpty
                      ? derivacion.ninoNombre[0].toUpperCase()
                      : '?',
                  style: const TextStyle(
                    fontSize:   14,
                    fontWeight: FontWeight.w800,
                    color:      AppColors.clinical,
                  ),
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      derivacion.ninoNombre.isNotEmpty
                          ? derivacion.ninoNombre
                          : 'Niño ID: ${derivacion.ninoId}',
                      style: const TextStyle(
                        fontSize:   14,
                        fontWeight: FontWeight.w700,
                        color:      AppColors.textPrimary,
                      ),
                    ),
                    if (derivacion.fechaDerivacion != null)
                      Text(
                        derivacion.fechaDerivacion!,
                        style: const TextStyle(
                            fontSize: 11, color: AppColors.textSecondary),
                      ),
                  ],
                ),
              ),
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                decoration: BoxDecoration(
                  color:        statusBg,
                  borderRadius: BorderRadius.circular(8),
                  border:       Border.all(color: statusColor.withValues(alpha: 0.3)),
                ),
                child: Text(
                  derivacion.status,
                  style: TextStyle(
                    fontSize:   10,
                    fontWeight: FontWeight.w700,
                    color:      statusColor,
                  ),
                ),
              ),
            ],
          ),
          if (derivacion.centroSalud != null) ...[
            const SizedBox(height: 10),
            Row(
              children: [
                const Icon(Icons.local_hospital_outlined,
                    size: 13, color: AppColors.textMuted),
                const SizedBox(width: 4),
                Text(
                  derivacion.centroSalud!,
                  style: const TextStyle(
                      fontSize: 12, color: AppColors.textSecondary),
                ),
              ],
            ),
          ],
          if (isPendiente && onAtender != null) ...[
            const SizedBox(height: 12),
            SizedBox(
              width: double.infinity,
              child: ElevatedButton.icon(
                onPressed: onAtender,
                icon:  const Icon(Icons.check_circle_outline, size: 16),
                label: const Text('Atender derivación'),
                style: ElevatedButton.styleFrom(
                  backgroundColor: AppColors.clinical,
                  foregroundColor: Colors.white,
                  padding: const EdgeInsets.symmetric(vertical: 10),
                  shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(10)),
                  textStyle: const TextStyle(
                      fontSize: 13, fontWeight: FontWeight.w600),
                ),
              ),
            ),
          ],
        ],
      ),
    );
  }
}
```

- [ ] **Step 5: Crear derivaciones_screen.dart**

```dart
// lib/features/medico/derivaciones/derivaciones_screen.dart
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../../core/theme/app_colors.dart';
import 'derivacion_card.dart';
import 'derivaciones_notifier.dart';

class DerivacionesScreen extends ConsumerWidget {
  const DerivacionesScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(derivacionesProvider);

    return Scaffold(
      backgroundColor: AppColors.surfacePage,
      appBar: AppBar(
        title:           const Text('Derivaciones'),
        backgroundColor: AppColors.surfaceCard,
        actions: [
          IconButton(
            icon:      const Icon(Icons.refresh),
            onPressed: () => ref.read(derivacionesProvider.notifier).refresh(),
          ),
        ],
      ),
      body: Column(
        children: [
          _FilterBar(
            current:  state.currentStatus,
            onFilter: ref.read(derivacionesProvider.notifier).filterByStatus,
          ),
          Expanded(child: _Body(state: state)),
        ],
      ),
    );
  }
}

class _FilterBar extends StatelessWidget {
  final String             current;
  final void Function(String) onFilter;

  const _FilterBar({required this.current, required this.onFilter});

  @override
  Widget build(BuildContext context) {
    return Container(
      color:   AppColors.surfaceCard,
      padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 10),
      child: Row(
        children: ['PENDIENTE', 'ATENDIDA'].map((s) {
          final isActive = current == s;
          return Expanded(
            child: GestureDetector(
              onTap: () => onFilter(s),
              child: Container(
                margin:  EdgeInsets.only(right: s == 'PENDIENTE' ? 8 : 0),
                padding: const EdgeInsets.symmetric(vertical: 10),
                decoration: BoxDecoration(
                  color: isActive ? AppColors.clinical : AppColors.surfacePage,
                  borderRadius: BorderRadius.circular(10),
                  border: Border.all(
                    color: isActive ? AppColors.clinical : AppColors.border,
                  ),
                ),
                child: Center(
                  child: Text(
                    s,
                    style: TextStyle(
                      fontSize:   12,
                      fontWeight: FontWeight.w700,
                      color: isActive ? Colors.white : AppColors.textSecondary,
                    ),
                  ),
                ),
              ),
            ),
          );
        }).toList(),
      ),
    );
  }
}

class _Body extends ConsumerWidget {
  final DerivacionesState state;
  const _Body({required this.state});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    if (state.isLoading) {
      return const Center(child: CircularProgressIndicator());
    }
    if (state.error != null) {
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Icon(Icons.error_outline,
                  color: AppColors.riskHigh, size: 44),
              const SizedBox(height: 12),
              Text(state.error!,
                  textAlign: TextAlign.center,
                  style: const TextStyle(
                      fontSize: 13, color: AppColors.textSecondary)),
              const SizedBox(height: 16),
              ElevatedButton(
                onPressed: () =>
                    ref.read(derivacionesProvider.notifier).refresh(),
                child: const Text('Reintentar'),
              ),
            ],
          ),
        ),
      );
    }
    if (state.derivaciones.isEmpty) {
      return Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const Icon(Icons.inbox_outlined,
                color: AppColors.textMuted, size: 44),
            const SizedBox(height: 12),
            Text(
              state.currentStatus == 'PENDIENTE'
                  ? 'No hay derivaciones pendientes'
                  : 'No hay derivaciones atendidas',
              style: const TextStyle(
                  fontSize: 13, color: AppColors.textSecondary),
            ),
          ],
        ),
      );
    }
    return RefreshIndicator(
      onRefresh: () => ref.read(derivacionesProvider.notifier).refresh(),
      child: ListView.builder(
        padding:     const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
        itemCount:   state.derivaciones.length,
        itemBuilder: (_, i) {
          final d = state.derivaciones[i];
          return DerivacionCard(
            key:      ValueKey(d.id),
            derivacion: d,
            onAtender: d.isPendiente
                ? () => context.push(
                      '/medico/atender/${d.id}',
                      extra: {'ninoNombre': d.ninoNombre},
                    )
                : null,
          );
        },
      ),
    );
  }
}
```

- [ ] **Step 6: Verificar**

```bash
flutter analyze lib/features/medico/derivaciones/
```
Esperado: `No issues found!`

---

## Task 4: AtenderScreen + AtenderNotifier + tests

**Files:**
- Create: `lib/features/medico/atender/atender_notifier.dart`
- Create: `lib/features/medico/atender/atender_screen.dart`
- Create: `test/features/medico/atender_notifier_test.dart`

- [ ] **Step 1: Crear atender_notifier.dart**

```dart
// lib/features/medico/atender/atender_notifier.dart
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/network/api_client.dart';

class AtenderState {
  final AsyncValue<void> submitState;
  const AtenderState({this.submitState = const AsyncData(null)});
}

final atenderProvider =
    StateNotifierProvider.autoDispose<AtenderNotifier, AtenderState>(
  (ref) => AtenderNotifier(ref.read(apiClientProvider)),
);

class AtenderNotifier extends StateNotifier<AtenderState> {
  final ApiClient _api;

  AtenderNotifier(this._api) : super(const AtenderState());

  Future<bool> submit({
    required String id,
    required String centroSalud,
  }) async {
    if (centroSalud.trim().isEmpty) return false;
    state = const AtenderState(submitState: AsyncLoading());
    try {
      await _api.atenderDerivacion(
          id: id, centroSalud: centroSalud.trim());
      state = const AtenderState(submitState: AsyncData(null));
      return true;
    } catch (e, st) {
      state = AtenderState(submitState: AsyncError(e, st));
      return false;
    }
  }
}
```

- [ ] **Step 2: Crear test**

```dart
// test/features/medico/atender_notifier_test.dart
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
    verifyNever(() => api.atenderDerivacion(id: any(named: 'id'),
        centroSalud: any(named: 'centroSalud')));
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
```

- [ ] **Step 3: Correr test**

```bash
flutter test test/features/medico/atender_notifier_test.dart -v
```
Esperado: 3/3 passed.

- [ ] **Step 4: Crear atender_screen.dart**

```dart
// lib/features/medico/atender/atender_screen.dart
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/theme/app_colors.dart';
import 'atender_notifier.dart';

class AtenderScreen extends ConsumerStatefulWidget {
  final String derivacionId;
  final String ninoNombre;

  const AtenderScreen({
    super.key,
    required this.derivacionId,
    required this.ninoNombre,
  });

  @override
  ConsumerState<AtenderScreen> createState() => _AtenderScreenState();
}

class _AtenderScreenState extends ConsumerState<AtenderScreen> {
  final _centroCtrl = TextEditingController();

  @override
  void dispose() {
    _centroCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final state     = ref.watch(atenderProvider);
    final isLoading = state.submitState is AsyncLoading;

    ref.listen<AtenderState>(atenderProvider, (_, next) {
      if (next.submitState is AsyncError) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(
                (next.submitState as AsyncError).error.toString()),
            backgroundColor: AppColors.riskHigh,
          ),
        );
      }
    });

    return Scaffold(
      backgroundColor: AppColors.surfacePage,
      appBar: AppBar(
        title:           const Text('Atender derivación'),
        backgroundColor: AppColors.surfaceCard,
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 24),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Container(
              padding: const EdgeInsets.all(14),
              decoration: BoxDecoration(
                color:        AppColors.clinicalLight,
                borderRadius: BorderRadius.circular(12),
              ),
              child: Row(
                children: [
                  const Icon(Icons.child_care,
                      color: AppColors.clinical, size: 18),
                  const SizedBox(width: 8),
                  Expanded(
                    child: Text(
                      widget.ninoNombre.isNotEmpty
                          ? widget.ninoNombre
                          : 'ID: ${widget.derivacionId}',
                      style: const TextStyle(
                        fontSize:   14,
                        fontWeight: FontWeight.w700,
                        color:      AppColors.clinical,
                      ),
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 28),
            const Text(
              'Centro de salud',
              style: TextStyle(
                fontSize:   13,
                fontWeight: FontWeight.w600,
                color:      AppColors.textPrimary,
              ),
            ),
            const SizedBox(height: 8),
            TextField(
              controller:  _centroCtrl,
              textCapitalization: TextCapitalization.words,
              decoration:  const InputDecoration(
                hintText: 'Ej: CS San Juan de Miraflores',
                prefixIcon: Icon(Icons.local_hospital_outlined,
                    color: AppColors.textMuted),
              ),
            ),
            const SizedBox(height: 10),
            const Text(
              'Escribe el nombre del centro de salud al que se deriva al paciente.',
              style: TextStyle(
                  fontSize: 12, color: AppColors.textSecondary, height: 1.4),
            ),
            const SizedBox(height: 36),
            ElevatedButton.icon(
              onPressed: isLoading
                  ? null
                  : () async {
                      final ok = await ref
                          .read(atenderProvider.notifier)
                          .submit(
                            id:          widget.derivacionId,
                            centroSalud: _centroCtrl.text,
                          );
                      if (ok && context.mounted) {
                        ScaffoldMessenger.of(context).showSnackBar(
                          const SnackBar(
                            content: Text('Derivación atendida ✓'),
                            backgroundColor: AppColors.riskLow,
                          ),
                        );
                        Navigator.of(context).pop();
                      }
                    },
              icon: isLoading
                  ? const SizedBox(
                      width: 18, height: 18,
                      child: CircularProgressIndicator(
                          strokeWidth: 2, color: Colors.white))
                  : const Icon(Icons.check_circle_outline),
              label: Text(isLoading ? 'Guardando…' : 'Confirmar atención'),
              style: ElevatedButton.styleFrom(
                backgroundColor: AppColors.clinical,
                foregroundColor: Colors.white,
                minimumSize:     const Size.fromHeight(48),
                shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(14)),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
```

- [ ] **Step 5: Verificar**

```bash
flutter analyze lib/features/medico/atender/
```
Esperado: `No issues found!`

---

## Task 5: PerfilScreen

**Files:**
- Create: `lib/features/medico/perfil/perfil_screen.dart`

- [ ] **Step 1: Crear perfil_screen.dart**

```dart
// lib/features/medico/perfil/perfil_screen.dart
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/auth/auth_provider.dart';
import '../../../core/theme/app_colors.dart';

class PerfilScreen extends ConsumerWidget {
  const PerfilScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final auth   = ref.watch(authProvider);
    final userId = auth.userId ?? 'Usuario';
    final role   = auth.role   ?? 'MÉDICO';

    return Scaffold(
      backgroundColor: AppColors.surfacePage,
      appBar: AppBar(
        title:           const Text('Perfil'),
        backgroundColor: AppColors.surfaceCard,
      ),
      body: ListView(
        padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 24),
        children: [
          Center(
            child: Column(
              children: [
                CircleAvatar(
                  radius:          40,
                  backgroundColor: AppColors.clinicalLight,
                  child: Text(
                    userId.isNotEmpty ? userId[0].toUpperCase() : 'M',
                    style: const TextStyle(
                      fontSize:   28,
                      fontWeight: FontWeight.w800,
                      color:      AppColors.clinical,
                    ),
                  ),
                ),
                const SizedBox(height: 12),
                Text(
                  userId,
                  style: const TextStyle(
                    fontSize:   18,
                    fontWeight: FontWeight.w700,
                    color:      AppColors.textPrimary,
                  ),
                ),
                const SizedBox(height: 6),
                Container(
                  padding: const EdgeInsets.symmetric(
                      horizontal: 12, vertical: 4),
                  decoration: BoxDecoration(
                    color:        AppColors.clinicalLight,
                    borderRadius: BorderRadius.circular(8),
                    border:       Border.all(
                        color: AppColors.clinical.withValues(alpha: 0.3)),
                  ),
                  child: Text(
                    role,
                    style: const TextStyle(
                      fontSize:   12,
                      fontWeight: FontWeight.w700,
                      color:      AppColors.clinical,
                    ),
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 40),
          const Divider(color: AppColors.border),
          const SizedBox(height: 8),
          ListTile(
            leading: const Icon(Icons.logout, color: AppColors.riskHigh),
            title: const Text(
              'Cerrar sesión',
              style: TextStyle(
                fontSize:   15,
                fontWeight: FontWeight.w600,
                color:      AppColors.riskHigh,
              ),
            ),
            onTap: () async {
              await ref.read(authProvider.notifier).logout();
            },
            shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(12)),
            tileColor:      AppColors.riskHighBg,
            contentPadding: const EdgeInsets.symmetric(
                horizontal: 16, vertical: 4),
          ),
          const SizedBox(height: 8),
          const Center(
            child: Text(
              'AnemiaguardV2 · v0.3.0',
              style: TextStyle(fontSize: 11, color: AppColors.textMuted),
            ),
          ),
        ],
      ),
    );
  }
}
```

- [ ] **Step 2: Verificar**

```bash
flutter analyze lib/features/medico/perfil/
```
Esperado: `No issues found!`

---

## Task 6: MedicoShell + app_router actualizado

**Files:**
- Create: `lib/features/medico/medico_shell.dart`
- Modify: `lib/core/router/app_router.dart` (reemplazar completo)

- [ ] **Step 1: Crear medico_shell.dart**

```dart
// lib/features/medico/medico_shell.dart
import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import '../../core/theme/app_colors.dart';

class MedicoShell extends StatelessWidget {
  final StatefulNavigationShell navigationShell;
  const MedicoShell({super.key, required this.navigationShell});

  static const _tabs = [
    _TabItem(
        icon:       Icons.home_outlined,
        activeIcon: Icons.home,
        label:      'Inicio'),
    _TabItem(
        icon:       Icons.medical_services_outlined,
        activeIcon: Icons.medical_services,
        label:      'Derivaciones'),
    _TabItem(
        icon:       Icons.person_outline,
        activeIcon: Icons.person,
        label:      'Perfil'),
  ];

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: navigationShell,
      bottomNavigationBar: BottomNavigationBar(
        currentIndex:        navigationShell.currentIndex,
        onTap:               navigationShell.goBranch,
        type:                BottomNavigationBarType.fixed,
        selectedItemColor:   AppColors.clinical,
        unselectedItemColor: AppColors.textMuted,
        backgroundColor:     AppColors.surfaceCard,
        elevation:           8,
        selectedLabelStyle:   const TextStyle(fontSize: 11, fontWeight: FontWeight.w700),
        unselectedLabelStyle: const TextStyle(fontSize: 11),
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
  const _TabItem(
      {required this.icon, required this.activeIcon, required this.label});
}
```

- [ ] **Step 2: Reemplazar app_router.dart completo**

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
import '../../features/medico/medico_shell.dart';
import '../../features/medico/home/medico_home_screen.dart';
import '../../features/medico/derivaciones/derivaciones_screen.dart';
import '../../features/medico/atender/atender_screen.dart';
import '../../features/medico/perfil/perfil_screen.dart';

final routerProvider = Provider<GoRouter>((ref) {
  return GoRouter(
    initialLocation: '/login',
    refreshListenable: _AuthListenable(ref),
    redirect: (context, state) {
      final auth = ref.read(authProvider);
      if (auth.isLoading) return null;

      final loggedIn   = auth.isAuthenticated;
      final authRoutes = ['/login', '/register', '/verify-email', '/forgot-password'];
      final onAuthRoute =
          authRoutes.any((r) => state.matchedLocation.startsWith(r));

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

      // ── PROMOTOR (BottomNav 4 tabs) ───────────────────────────────────────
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

      // ── MÉDICO (BottomNav 3 tabs) ─────────────────────────────────────────
      StatefulShellRoute.indexedStack(
        builder: (context, state, shell) =>
            MedicoShell(navigationShell: shell),
        branches: [
          StatefulShellBranch(routes: [
            GoRoute(
              path:    '/medico/home',
              builder: (_, __) => const MedicoHomeScreen(),
            ),
          ]),
          StatefulShellBranch(routes: [
            GoRoute(
              path:    '/medico/derivaciones',
              builder: (_, __) => const DerivacionesScreen(),
            ),
          ]),
          StatefulShellBranch(routes: [
            GoRoute(
              path:    '/medico/perfil',
              builder: (_, __) => const PerfilScreen(),
            ),
          ]),
        ],
      ),

      // ── Atender derivación (full-screen, sin shell) ───────────────────────
      GoRoute(
        path: '/medico/atender/:id',
        builder: (context, state) {
          final id    = state.pathParameters['id']!;
          final extra = state.extra as Map<String, String>?;
          return AtenderScreen(
            derivacionId: id,
            ninoNombre:   extra?['ninoNombre'] ?? '',
          );
        },
      ),
    ],
  );
});

class _AuthListenable extends ChangeNotifier {
  _AuthListenable(Ref ref) {
    ref.listen<AuthState>(authProvider, (_, __) => notifyListeners());
  }
}
```

- [ ] **Step 3: Verificar**

```bash
flutter analyze lib/core/router/ lib/features/medico/medico_shell.dart
```
Esperado: `No issues found!`

---

## Task 7: Integración final Sprint 3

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
- `test/core/auth_provider_test.dart` (4 tests)
- `test/features/auth/login_notifier_test.dart` (3 tests)
- `test/features/auth/register_notifier_test.dart` (4 tests)
- `test/features/auth/verify_email_notifier_test.dart` (3 tests)
- `test/features/promotor/promotor_home_notifier_test.dart` (2 tests)
- `test/features/promotor/ninos/ninos_notifier_test.dart` (5 tests)
- `test/features/promotor/nueva_visita/nueva_visita_notifier_test.dart` (5 tests)
- `test/features/promotor/sync/sync_notifier_test.dart` (2 tests)
- `test/features/medico/medico_home_notifier_test.dart` (2 tests)
- `test/features/medico/derivaciones_notifier_test.dart` (4 tests)
- `test/features/medico/atender_notifier_test.dart` (3 tests)
- `test/widget_test.dart` (1 placeholder)

Total esperado: **38 tests, todos pasan**.

---

## Sprints siguientes

| Sprint | Contenido | Plan |
|---|---|---|
| **Sprint 4** | Offline sync completo, push notifications (FCM), UI polish | `2026-06-07-mobile-sprint4-sync-polish.md` |

---

*Plan generado el 2026-06-07 · AnemiaguardV2 · Flutter + Riverpod + GoRouter — Sprint 3 MÉDICO*
