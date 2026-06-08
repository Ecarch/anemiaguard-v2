import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/network/api_client.dart';

final forgotPasswordProvider =
    StateNotifierProvider.autoDispose<ForgotPasswordNotifier, AsyncValue<bool>>(
  (ref) => ForgotPasswordNotifier(ref.read(apiClientProvider)),
);

class ForgotPasswordNotifier extends StateNotifier<AsyncValue<bool>> {
  final ApiClient _api;
  ForgotPasswordNotifier(this._api) : super(const AsyncData(false));

  Future<void> send(String email) async {
    final rx = RegExp(r'^[\w\.-]+@[\w\.-]+\.\w+$');
    if (!rx.hasMatch(email)) {
      state = AsyncError('Ingresa un correo válido', StackTrace.current);
      return;
    }
    state = const AsyncLoading();
    try {
      await _api.forgotPassword(email);
      state = const AsyncData(true);
    } catch (e, st) {
      state = AsyncError('No pudimos enviar el enlace. Intenta de nuevo.', st);
    }
  }
}
