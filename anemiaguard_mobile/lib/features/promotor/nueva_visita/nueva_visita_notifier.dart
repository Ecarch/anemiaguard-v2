import 'package:drift/drift.dart' show Value;
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:uuid/uuid.dart';
import '../../../core/storage/app_database.dart';
import '../../../core/storage/visit_dao.dart';
import '../models/nino_model.dart';

class NuevaVisitaState {
  final NinoModel?        ninoSeleccionado;
  final double?           peso;
  final double?           talla;
  final String?           imagePath;
  final AsyncValue<void>  saveState;

  const NuevaVisitaState({
    this.ninoSeleccionado,
    this.peso,
    this.talla,
    this.imagePath,
    this.saveState = const AsyncData(null),
  });

  bool get canSave => ninoSeleccionado != null && imagePath != null;

  NuevaVisitaState copyWith({
    NinoModel?        ninoSeleccionado,
    double?           peso,
    double?           talla,
    String?           imagePath,
    AsyncValue<void>? saveState,
    bool clearImage = false,
  }) => NuevaVisitaState(
    ninoSeleccionado: ninoSeleccionado ?? this.ninoSeleccionado,
    peso:             peso             ?? this.peso,
    talla:            talla            ?? this.talla,
    imagePath:        clearImage ? null : (imagePath ?? this.imagePath),
    saveState:        saveState        ?? this.saveState,
  );
}

final nuevaVisitaProvider =
    StateNotifierProvider.autoDispose<NuevaVisitaNotifier, NuevaVisitaState>(
  (ref) => NuevaVisitaNotifier(ref.read(dbProvider).visitDao),
);

class NuevaVisitaNotifier extends StateNotifier<NuevaVisitaState> {
  final VisitDao _dao;
  static const _uuid = Uuid();

  NuevaVisitaNotifier(this._dao) : super(const NuevaVisitaState());

  void selectNino(NinoModel nino) =>
      state = state.copyWith(ninoSeleccionado: nino);

  void setPeso(double? v)     => state = state.copyWith(peso: v);
  void setTalla(double? v)    => state = state.copyWith(talla: v);
  void setImagePath(String p) => state = state.copyWith(imagePath: p);

  Future<bool> guardar() async {
    if (!state.canSave) return false;
    state = state.copyWith(saveState: const AsyncLoading());
    try {
      final id = _uuid.v4();
      await _dao.upsert(LocalVisitsCompanion(
        id:        Value(id),
        syncUuid:  Value(id),
        ninoId:    Value(state.ninoSeleccionado!.id),
        peso:      Value(state.peso),
        talla:     Value(state.talla),
        imagePath: Value(state.imagePath),
        createdAt: Value(DateTime.now()),
      ));
      state = state.copyWith(saveState: const AsyncData(null));
      return true;
    } catch (e, st) {
      state = state.copyWith(saveState: AsyncError(e, st));
      return false;
    }
  }
}
