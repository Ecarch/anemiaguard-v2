import 'dart:convert';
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
      final data         = await _api.login(email: email, password: password);
      final accessToken  = data['accessToken']  as String;
      final refreshToken = data['refreshToken'] as String;
      final rolesList = data['roles'] as List<dynamic>? ?? [];
      final role      = rolesList.isNotEmpty ? rolesList.first as String : '';
      final userId      = _subFromJwt(accessToken);
      final displayName = _displayNameFromEmail(email);
      await _auth.save(
        accessToken:  accessToken,
        refreshToken: refreshToken,
        role:         role,
        userId:       userId,
        displayName:  displayName,
      );
      state = const AsyncData(null);
    } catch (e, st) {
      state = AsyncError(_friendlyError(e), st);
    }
  }

  String _displayNameFromEmail(String email) {
    final local = email.split('@').first;
    return local.split(RegExp(r'[._\-]'))
        .where((p) => p.isNotEmpty)
        .map((p) => p[0].toUpperCase() + p.substring(1))
        .join(' ');
  }

  String _subFromJwt(String token) {
    try {
      final payload = token.split('.')[1];
      final padded  = payload + '=' * ((4 - payload.length % 4) % 4);
      final decoded = utf8.decode(base64Url.decode(padded));
      final map     = jsonDecode(decoded) as Map<String, dynamic>;
      return map['sub'] as String? ?? '';
    } catch (_) {
      return '';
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
