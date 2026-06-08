import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/network/api_client.dart';
import '../models/nino_model.dart';

class NinosState {
  final List<NinoModel> all;
  final List<NinoModel> filtered;
  final String          query;
  final bool            isLoading;
  final String?         error;

  const NinosState({
    this.all       = const [],
    this.filtered  = const [],
    this.query     = '',
    this.isLoading = true,
    this.error,
  });

  NinosState copyWith({
    List<NinoModel>? all,
    List<NinoModel>? filtered,
    String?          query,
    bool?            isLoading,
    String?          error,
    bool             clearError = false,
  }) => NinosState(
    all:       all       ?? this.all,
    filtered:  filtered  ?? this.filtered,
    query:     query     ?? this.query,
    isLoading: isLoading ?? this.isLoading,
    error:     clearError ? null : (error ?? this.error),
  );
}

final ninosProvider =
    StateNotifierProvider.autoDispose<NinosNotifier, NinosState>(
  (ref) => NinosNotifier(ref.read(apiClientProvider)),
);

class NinosNotifier extends StateNotifier<NinosState> {
  final ApiClient _api;

  NinosNotifier(this._api) : super(const NinosState()) {
    _load();
  }

  Future<void> _load() async {
    try {
      final data   = await _api.getNinos();
      final models = data
          .map((e) => NinoModel.fromJson(e as Map<String, dynamic>))
          .toList();
      state = state.copyWith(
          all: models, filtered: models, isLoading: false, clearError: true);
    } catch (_) {
      state = state.copyWith(
        isLoading: false,
        error: 'No se pudo cargar la lista. Verifica tu conexión.',
      );
    }
  }

  void search(String query) {
    final q        = query.toLowerCase();
    final filtered = q.isEmpty
        ? state.all
        : state.all
            .where((n) =>
                n.nombreCompleto.toLowerCase().contains(q) ||
                (n.zona?.toLowerCase().contains(q) ?? false))
            .toList();
    state = state.copyWith(filtered: filtered, query: query);
  }

  Future<void> refresh() {
    state = const NinosState();
    return _load();
  }
}
