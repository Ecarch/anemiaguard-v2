import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../storage/auth_storage.dart';
import 'auth_state.dart';

final authProvider = StateNotifierProvider<AuthNotifier, AuthState>(
  (ref) => AuthNotifier(ref.read(authStorageProvider)),
);

class AuthNotifier extends StateNotifier<AuthState> {
  final AuthStorage _storage;
  late final Future<void> restoreFuture;

  AuthNotifier(this._storage) : super(const AuthState()) {
    restoreFuture = _restore();
  }

  Future<void> _restore() async {
    state = state.copyWith(isLoading: true);
    final token  = await _storage.getAccessToken();
    final role   = await _storage.getRole();
    final userId = await _storage.getUserId();
    if (!mounted) return;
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
