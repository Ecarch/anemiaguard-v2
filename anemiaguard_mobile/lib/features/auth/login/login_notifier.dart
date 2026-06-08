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
