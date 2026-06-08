import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/network/api_client.dart';

class MedicoHomeState {
  final int  pendingCount;
  final bool isLoading;

  const MedicoHomeState({
    this.pendingCount = 0,
    this.isLoading    = true,
  });

  MedicoHomeState copyWith({int? pendingCount, bool? isLoading}) =>
      MedicoHomeState(
        pendingCount: pendingCount ?? this.pendingCount,
        isLoading:    isLoading    ?? this.isLoading,
      );
}

final medicoHomeProvider =
    StateNotifierProvider.autoDispose<MedicoHomeNotifier, MedicoHomeState>(
  (ref) => MedicoHomeNotifier(ref.read(apiClientProvider)),
);

class MedicoHomeNotifier extends StateNotifier<MedicoHomeState> {
  final ApiClient _api;

  MedicoHomeNotifier(this._api) : super(const MedicoHomeState()) {
    _load();
  }

  Future<void> _load() async {
    try {
      final list = await _api.getDerivaciones(status: 'PENDIENTE');
      state = state.copyWith(pendingCount: list.length, isLoading: false);
    } catch (_) {
      state = state.copyWith(pendingCount: 0, isLoading: false);
    }
  }

  Future<void> refresh() => _load();
}
