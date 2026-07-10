import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../storage/auth_storage.dart';
import 'jwt_interceptor.dart';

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

  Future<List<dynamic>> getNinos() async {
    final res  = await dio.get('/ninos', queryParameters: {'size': 200, 'sort': 'lastName,asc'});
    final data = res.data;
    if (data is Map<String, dynamic>) {
      return data['content'] as List<dynamic>? ?? [];
    }
    return data as List<dynamic>? ?? [];
  }

  Future<Map<String, dynamic>> createNino(Map<String, dynamic> data) async {
    final res = await dio.post('/ninos', data: data);
    return res.data as Map<String, dynamic>;
  }

  Future<Map<String, dynamic>> createVisita(Map<String, dynamic> data) async {
    final res = await dio.post('/visitas', data: data);
    return res.data as Map<String, dynamic>;
  }

  Future<Map<String, dynamic>> uploadImagen({
    required String visitaId,
    required String imagePath,
  }) async {
    final form = FormData.fromMap({
      'file': await MultipartFile.fromFile(imagePath, filename: 'conjuntiva.jpg'),
    });
    final res = await dio.post('/visitas/$visitaId/imagen', data: form);
    return res.data as Map<String, dynamic>;
  }

  Future<Map<String, dynamic>> getResultadoIa(String visitaId) async {
    final res = await dio.get('/visitas/$visitaId/resultado');
    return res.data as Map<String, dynamic>;
  }

  Future<Map<String, dynamic>> syncVisitas(List<Map<String, dynamic>> items) async {
    final res = await dio.post('/visitas/sync', data: {'items': items});
    return res.data as Map<String, dynamic>;
  }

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
