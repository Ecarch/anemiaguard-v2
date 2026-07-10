import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/network/api_client.dart';

final verifyEmailProvider =
    StateNotifierProvider.autoDispose<VerifyEmailNotifier, AsyncValue<bool>>(
  (ref) => VerifyEmailNotifier(ref.read(apiClientProvider)),
);

class VerifyEmailNotifier extends StateNotifier<AsyncValue<bool>> {
  final ApiClient _api;
  VerifyEmailNotifier(this._api) : super(const AsyncData(false));

  Future<void> verify({required String email, required String code}) async {
    if (code.length != 6) {
      state = AsyncError('Ingresa los 6 dígitos', StackTrace.current);
      return;
    }
    state = const AsyncLoading();
    try {
      await _api.verifyEmail(email: email, code: code);
      state = const AsyncData(true);
    } catch (e, st) {
      state = AsyncError(
          e.toString().contains('400') ? 'Código incorrecto' : 'Error al verificar', st);
    }
  }
}
