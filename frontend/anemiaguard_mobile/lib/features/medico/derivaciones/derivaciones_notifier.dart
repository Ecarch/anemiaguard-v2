import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/network/api_client.dart';
import '../models/derivacion_model.dart';

class DerivacionesState {
  final List<DerivacionModel> derivaciones;
  final String                currentStatus;
  final bool                  isLoading;
  final String?               error;

  const DerivacionesState({
    this.derivaciones   = const [],
    this.currentStatus  = 'PENDIENTE',
    this.isLoading      = true,
    this.error,
  });

  DerivacionesState copyWith({
    List<DerivacionModel>? derivaciones,
    String?                currentStatus,
    bool?                  isLoading,
    String?                error,
    bool                   clearError = false,
  }) =>
      DerivacionesState(
        derivaciones:  derivaciones  ?? this.derivaciones,
        currentStatus: currentStatus ?? this.currentStatus,
        isLoading:     isLoading     ?? this.isLoading,
        error:         clearError ? null : (error ?? this.error),
      );
}

final derivacionesProvider =
    StateNotifierProvider.autoDispose<DerivacionesNotifier, DerivacionesState>(
  (ref) => DerivacionesNotifier(ref.read(apiClientProvider)),
);

class DerivacionesNotifier extends StateNotifier<DerivacionesState> {
  final ApiClient _api;

  DerivacionesNotifier(this._api) : super(const DerivacionesState()) {
    _load('PENDIENTE');
  }

  Future<void> _load(String status) async {
    state = state.copyWith(
        isLoading: true, currentStatus: status, clearError: true);
    try {
      final data = await _api.getDerivaciones(status: status);
      final list = data
          .map((e) => DerivacionModel.fromJson(e as Map<String, dynamic>))
          .toList();
      state = state.copyWith(derivaciones: list, isLoading: false);
    } catch (_) {
      state = state.copyWith(
        isLoading: false,
        error:     'No se pudo cargar las derivaciones.',
      );
    }
  }

  Future<void> filterByStatus(String status) => _load(status);

  Future<void> refresh() => _load(state.currentStatus);
}
