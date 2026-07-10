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
import '../../features/promotor/ninos/registrar_nino_screen.dart';
import '../../features/medico/medico_shell.dart';
import '../../features/medico/home/medico_home_screen.dart';
import '../../features/medico/derivaciones/derivaciones_screen.dart';
import '../../features/medico/atender/atender_screen.dart';
import '../../features/medico/perfil/perfil_screen.dart';
import '../../features/splash/splash_screen.dart';

final routerProvider = Provider<GoRouter>((ref) {
  return GoRouter(
    initialLocation: '/splash',
    refreshListenable: _AuthListenable(ref),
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
    routes: [
      // ── Splash ────────────────────────────────────────────────────────────
      GoRoute(
        path:    '/splash',
        builder: (_, __) => const SplashScreen(),
      ),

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

      // ── Registrar niño (full-screen, sin shell) ──────────────────────────
      GoRoute(
        path:    '/registrar-nino',
        builder: (_, __) => const RegistrarNinoScreen(),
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
