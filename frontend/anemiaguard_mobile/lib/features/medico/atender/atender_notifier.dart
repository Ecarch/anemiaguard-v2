import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/network/api_client.dart';

class AtenderState {
  final AsyncValue<void> submitState;
  const AtenderState({this.submitState = const AsyncData(null)});
}

final atenderProvider =
    StateNotifierProvider.autoDispose<AtenderNotifier, AtenderState>(
  (ref) => AtenderNotifier(ref.read(apiClientProvider)),
);

class AtenderNotifier extends StateNotifier<AtenderState> {
  final ApiClient _api;

  AtenderNotifier(this._api) : super(const AtenderState());

  Future<bool> submit({
    required String id,
    required String centroSalud,
  }) async {
    if (centroSalud.trim().isEmpty) return false;
    state = const AtenderState(submitState: AsyncLoading());
    try {
      await _api.atenderDerivacion(id: id, centroSalud: centroSalud.trim());
      state = const AtenderState(submitState: AsyncData(null));
      return true;
    } catch (e, st) {
      state = AtenderState(submitState: AsyncError(e, st));
      return false;
    }
  }
}
