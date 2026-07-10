# Sprint 4 — Polish & Auto-sync Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add DateFormatter utility, real-time connectivity provider, auto-sync on screen open, and a SplashScreen — all without adding new packages.

**Architecture:** Three production additions — a pure-Dart `DateFormatter` utility, a `ConnectivityService` wrapping `connectivity_plus` as a Riverpod `StreamProvider<bool>`, and a `SplashScreen` wired as the initial route (GoRouter redirect handles auth-restore navigation). `SyncNotifier._load()` gains auto-sync: if online and pending visits exist, it fires `sync()` immediately after loading.

**Tech Stack:** Flutter, Riverpod 2.5, GoRouter 14, connectivity_plus ^6.0.3, intl ^0.19.0 (already in pubspec), mocktail, flutter_test.

---

## File Map

| Status | Path | Responsibility |
|--------|------|----------------|
| CREATE | `lib/core/utils/date_formatter.dart` | Pure-Dart date formatting via `intl` |
| CREATE | `lib/core/network/connectivity_service.dart` | `isOnlineProvider` StreamProvider<bool> |
| CREATE | `lib/features/splash/splash_screen.dart` | App loading screen while auth restores |
| MODIFY | `lib/main.dart` | Add `initializeDateFormatting('es', null)` |
| MODIFY | `lib/features/promotor/sync/sync_screen.dart` | Use `isOnlineProvider` for chip + button |
| MODIFY | `lib/features/promotor/sync/sync_notifier.dart` | Auto-sync in `_load()` + live check in `sync()` |
| MODIFY | `lib/features/medico/derivaciones/derivacion_card.dart` | Use `DateFormatter.fromString()` |
| MODIFY | `lib/core/router/app_router.dart` | Add `/splash` route, updated redirect logic |
| CREATE | `test/core/date_formatter_test.dart` | 3 unit tests |

---

## Task 1: DateFormatter utility + locale init

**Files:**
- Create: `lib/core/utils/date_formatter.dart`
- Modify: `lib/main.dart`
- Modify: `lib/features/promotor/sync/sync_screen.dart` (`_PendingVisitRow.build`)
- Modify: `lib/features/medico/derivaciones/derivacion_card.dart` (line 68)
- Test: `test/core/date_formatter_test.dart`

- [ ] **Step 1: Create `lib/core/utils/date_formatter.dart`**

```dart
import 'package:intl/intl.dart';

class DateFormatter {
  static final _short = DateFormat('dd/MM/yyyy');

  static String short(DateTime dt) => _short.format(dt);

  static String? fromString(String? s) {
    if (s == null || s.isEmpty) return null;
    try {
      return short(DateTime.parse(s));
    } catch (_) {
      return s;
    }
  }
}
```

Note: `dd/MM/yyyy` is purely numeric so it requires no locale initialization at runtime. `initializeDateFormatting` is added to `main.dart` for forward-compatibility (future month-name formats).

- [ ] **Step 2: Write `test/core/date_formatter_test.dart`**

```dart
import 'package:flutter_test/flutter_test.dart';
import 'package:anemiaguard_mobile/core/utils/date_formatter.dart';

void main() {
  test('short formats DateTime to dd/MM/yyyy', () {
    expect(DateFormatter.short(DateTime(2024, 1, 5)), '05/01/2024');
  });

  test('fromString parses ISO date string', () {
    expect(DateFormatter.fromString('2024-03-07'), '07/03/2024');
  });

  test('fromString returns null for null input', () {
    expect(DateFormatter.fromString(null), isNull);
  });
}
```

- [ ] **Step 3: Run new tests to verify they pass**

```bash
cd "X:/JAVA 2026/anemaguard-v2/anemiaguard_mobile"
flutter test test/core/date_formatter_test.dart --reporter=compact
```

Expected: 3/3 PASS

- [ ] **Step 4: Update `lib/main.dart` — add locale init**

Replace the existing `main()`:
```dart
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:intl/date_symbol_data_local.dart';
import 'core/router/app_router.dart';
import 'core/theme/app_theme.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await initializeDateFormatting('es', null);
  runApp(const ProviderScope(child: AnemiaguardApp()));
}

class AnemiaguardApp extends ConsumerWidget {
  const AnemiaguardApp({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final router = ref.watch(routerProvider);
    return MaterialApp.router(
      title:                      'AnemiaguardV2',
      debugShowCheckedModeBanner: false,
      theme:                      AppTheme.light,
      routerConfig:               router,
    );
  }
}
```

- [ ] **Step 5: Apply DateFormatter in `sync_screen.dart` `_PendingVisitRow`**

In `lib/features/promotor/sync/sync_screen.dart`, add import at top:
```dart
import '../../../core/utils/date_formatter.dart';
```

Replace line with raw date formatting:
```dart
// OLD (line ~232):
'${visit.createdAt.day}/${visit.createdAt.month}/${visit.createdAt.year}',
// NEW:
DateFormatter.short(visit.createdAt),
```

- [ ] **Step 6: Apply DateFormatter in `derivacion_card.dart`**

In `lib/features/medico/derivaciones/derivacion_card.dart`, add import at top:
```dart
import '../../../core/utils/date_formatter.dart';
```

Replace the `fechaDerivacion` text (currently line 68):
```dart
// OLD:
derivacion.fechaDerivacion!,
// NEW:
DateFormatter.fromString(derivacion.fechaDerivacion) ?? derivacion.fechaDerivacion!,
```

- [ ] **Step 7: Run all tests**

```bash
flutter test --reporter=compact
```

Expected: 41+ tests (38 existing + 3 new) all PASS

- [ ] **Step 8: Commit**

```bash
cd "X:/JAVA 2026/anemaguard-v2/anemiaguard_mobile"
git add lib/core/utils/date_formatter.dart lib/main.dart \
    lib/features/promotor/sync/sync_screen.dart \
    lib/features/medico/derivaciones/derivacion_card.dart \
    test/core/date_formatter_test.dart
git commit -m "feat(s4-t1): DateFormatter utility + locale init + apply to sync/derivaciones"
```

---

## Task 2: ConnectivityService + SyncNotifier auto-sync

**Files:**
- Create: `lib/core/network/connectivity_service.dart`
- Modify: `lib/features/promotor/sync/sync_screen.dart` (connectivity chip + button)
- Modify: `lib/features/promotor/sync/sync_notifier.dart` (`_load()` auto-sync, `sync()` live check)

- [ ] **Step 1: Create `lib/core/network/connectivity_service.dart`**

```dart
import 'package:connectivity_plus/connectivity_plus.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

/// Emits `true` when device is online, `false` when offline.
/// Uses connectivity_plus v6 API where both check and stream
/// return `List<ConnectivityResult>`.
final connectivityStreamProvider = StreamProvider.autoDispose<bool>((ref) async* {
  final initial = await Connectivity().checkConnectivity();
  yield !initial.contains(ConnectivityResult.none);
  await for (final results in Connectivity().onConnectivityChanged) {
    yield !results.contains(ConnectivityResult.none);
  }
});

/// Synchronous bool derived from the stream; defaults to `false` while
/// the stream hasn't emitted its first value.
final isOnlineProvider = Provider.autoDispose<bool>(
  (ref) => ref.watch(connectivityStreamProvider).valueOrNull ?? false,
);
```

- [ ] **Step 2: Update `sync_screen.dart` — use isOnlineProvider**

In `lib/features/promotor/sync/sync_screen.dart`, add import:
```dart
import '../../../core/network/connectivity_service.dart';
```

In `SyncScreen.build()`, add `isOnlineProvider` watch right after `state`:
```dart
final state    = ref.watch(syncProvider);
final isOnline = ref.watch(isOnlineProvider); // live connectivity
```

Update the `_ConnectivityChip` call (replace `state.isOnline` with `isOnline`):
```dart
_ConnectivityChip(isOnline: isOnline),
```

Update the sync button `onPressed` guard:
```dart
onPressed: isOnline &&
        state.pendingVisits.isNotEmpty &&
        state.syncResult is! AsyncLoading
    ? () => ref.read(syncProvider.notifier).sync()
    : null,
```

Update the "no internet" hint text condition:
```dart
if (!isOnline) ...[
```

- [ ] **Step 3: Update `sync_notifier.dart` — auto-sync + live check in `sync()`**

Replace `_load()` body (add auto-sync after state update):
```dart
Future<void> _load() async {
  final pending  = await _dao.findUnsyncedVisits();
  final isOnline = await _isOnline();
  state = state.copyWith(
    pendingVisits: pending,
    isLoading:     false,
    isOnline:      isOnline,
  );
  if (isOnline && pending.isNotEmpty) {
    sync(); // auto-sync on open when conditions met
  }
}
```

Replace the guard at the start of `sync()` to use live connectivity instead of stale state:
```dart
Future<void> sync() async {
  final online = await _isOnline();
  if (!online || state.pendingVisits.isEmpty) return;
  state = state.copyWith(isOnline: online, syncResult: const AsyncLoading());
  // ... rest of the method unchanged
```

Full updated `sync()` for reference:
```dart
Future<void> sync() async {
  final online = await _isOnline();
  if (!online || state.pendingVisits.isEmpty) return;
  state = state.copyWith(isOnline: online, syncResult: const AsyncLoading());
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
```

- [ ] **Step 4: Run all tests — existing tests must still pass**

Both existing `sync_notifier_test.dart` tests use `isOnline: false` and empty pending list, so:
- `_load()` auto-sync: `pending.isNotEmpty` → `false` → no `sync()` call ✓
- `sync()` live check: `_isOnline()` is injected as `() async => false` → returns early ✓

```bash
flutter test --reporter=compact
```

Expected: 41+ PASS, 0 FAIL

- [ ] **Step 5: Commit**

```bash
git add lib/core/network/connectivity_service.dart \
    lib/features/promotor/sync/sync_screen.dart \
    lib/features/promotor/sync/sync_notifier.dart
git commit -m "feat(s4-t2): ConnectivityService provider + auto-sync on SyncScreen open"
```

---

## Task 3: SplashScreen + router update

**Files:**
- Create: `lib/features/splash/splash_screen.dart`
- Modify: `lib/core/router/app_router.dart`

- [ ] **Step 1: Create `lib/features/splash/splash_screen.dart`**

```dart
import 'package:flutter/material.dart';
import '../../core/theme/app_colors.dart';

class SplashScreen extends StatelessWidget {
  const SplashScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: AppColors.primary,
      body: Center(
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Container(
              width:  80,
              height: 80,
              decoration: BoxDecoration(
                color:        Colors.white.withValues(alpha: 0.15),
                borderRadius: BorderRadius.circular(22),
              ),
              child: const Icon(
                Icons.health_and_safety,
                color: Colors.white,
                size:  44,
              ),
            ),
            const SizedBox(height: 24),
            const Text(
              'AnemiaguardV2',
              style: TextStyle(
                fontSize:   26,
                fontWeight: FontWeight.w800,
                color:      Colors.white,
                letterSpacing: 0.5,
              ),
            ),
            const SizedBox(height: 6),
            const Text(
              'Detección temprana de anemia',
              style: TextStyle(fontSize: 13, color: Colors.white60),
            ),
            const SizedBox(height: 64),
            const CircularProgressIndicator(
              color:       Colors.white54,
              strokeWidth: 2,
            ),
          ],
        ),
      ),
    );
  }
}
```

- [ ] **Step 2: Update `lib/core/router/app_router.dart`**

Add import for SplashScreen:
```dart
import '../../features/splash/splash_screen.dart';
```

Change `initialLocation`:
```dart
initialLocation: '/splash',
```

Replace the entire `redirect` function:
```dart
redirect: (context, state) {
  final auth     = ref.read(authProvider);
  final onSplash = state.matchedLocation == '/splash';

  // While auth is loading → send everyone to splash
  if (auth.isLoading) {
    return onSplash ? null : '/splash';
  }

  // Auth loaded + on splash → navigate to destination
  if (onSplash) {
    if (!auth.isAuthenticated) return '/login';
    return auth.role == 'MEDICO' ? '/medico/home' : '/home';
  }

  // Normal auth guard for all other routes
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
```

Add `/splash` route in the `routes` list (before the `// ── Auth` block):
```dart
routes: [
  // ── Splash ───────────────────────────────────────────────────────────
  GoRoute(
    path:    '/splash',
    builder: (_, __) => const SplashScreen(),
  ),

  // ── Auth ... (existing routes unchanged below)
```

- [ ] **Step 3: Run all tests**

```bash
flutter test --reporter=compact
```

Expected: 41+ PASS

- [ ] **Step 4: flutter analyze**

```bash
flutter analyze lib/
```

Expected: No issues.

- [ ] **Step 5: Commit**

```bash
git add lib/features/splash/splash_screen.dart \
    lib/core/router/app_router.dart
git commit -m "feat(s4-t3): SplashScreen + router auth-restore redirect"
```

---

## Task 4: Integration final

**Files:** read-only verification pass

- [ ] **Step 1: Full analyze**

```bash
cd "X:/JAVA 2026/anemaguard-v2/anemiaguard_mobile"
flutter analyze lib/ test/
```

Expected: No issues (0 warnings, 0 errors).

- [ ] **Step 2: Full test suite**

```bash
flutter test --reporter=expanded
```

Expected: **41 tests** (38 Sprint 1-3 + 3 DateFormatter), all PASS.

- [ ] **Step 3: Verify key files exist**

```bash
ls lib/core/utils/date_formatter.dart \
   lib/core/network/connectivity_service.dart \
   lib/features/splash/splash_screen.dart \
   test/core/date_formatter_test.dart
```

All four files must be present.

- [ ] **Step 4: Final commit (if any pending changes)**

```bash
git status
# If clean, nothing to do.
# If pending: git add . && git commit -m "chore(s4-t4): integration final polish"
```

---

## Sprint 4 Deliverables Summary

| Deliverable | File | Tests |
|-------------|------|-------|
| DateFormatter | `lib/core/utils/date_formatter.dart` | 3 |
| Locale init | `lib/main.dart` | — |
| Date in SyncScreen | `sync_screen.dart` | — |
| Date in DerivacionCard | `derivacion_card.dart` | — |
| isOnlineProvider | `lib/core/network/connectivity_service.dart` | — |
| Real-time connectivity chip | `sync_screen.dart` | — |
| Auto-sync on open | `sync_notifier.dart` | — (safe with existing tests) |
| SplashScreen | `lib/features/splash/splash_screen.dart` | — |
| Router with /splash | `lib/core/router/app_router.dart` | — |
| **Total new tests** | | **41** (38+3) |
