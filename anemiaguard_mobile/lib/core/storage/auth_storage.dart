import 'package:flutter_riverpod/flutter_riverpod.dart';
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
  (ref) => const AuthStorage(FlutterSecureStorage()),
);
