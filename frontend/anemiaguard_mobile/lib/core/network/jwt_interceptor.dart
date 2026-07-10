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
        final newToken   = res.data['accessToken']  as String;
        final newRefresh = res.data['refreshToken'] as String;
        final role        = await _storage.getRole()        ?? '';
        final userId      = await _storage.getUserId()      ?? '';
        final displayName = await _storage.getDisplayName() ?? '';
        await _storage.saveTokens(
          accessToken:  newToken,
          refreshToken: newRefresh,
          role:         role,
          userId:       userId,
          displayName:  displayName,
        );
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
