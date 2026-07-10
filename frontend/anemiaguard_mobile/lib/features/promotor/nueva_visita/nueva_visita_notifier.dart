import 'package:drift/drift.dart' show Value;
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:uuid/uuid.dart';
import '../../../core/network/api_client.dart';
import '../../../core/storage/app_database.dart';
import '../../../core/storage/visit_dao.dart';
import '../models/nino_model.dart';

class UploadResult {
  final String       visitaId;
  final bool         imageValid;
  final double       qualityScore;
  final bool         analisisEncolado;
  final List<String> failedReasons;
  final String?      pallorLevel;
  final String?      riskLevel;
  final String?      recommendedAction;
  final String?      confiabilidadNivel;  // "alta" | "media" | "baja"
  final bool?        sugerirRecaptura;

  const UploadResult({
    required this.visitaId,
    required this.imageValid,
    required this.qualityScore,
    required this.analisisEncolado,
    this.failedReasons = const [],
    this.pallorLevel,
    this.riskLevel,
    this.recommendedAction,
    this.confiabilidadNivel,
    this.sugerirRecaptura,
  });

  bool get hasFullResult => pallorLevel != null && riskLevel != null;
}

class NuevaVisitaState {
  final NinoModel?       ninoSeleccionado;
  final double?          peso;
  final double?          talla;
  final String?          imagePath;
  final AsyncValue<void> saveState;
  final UploadResult?    uploadResult;
  final bool             offlineSaved;

  const NuevaVisitaState({
    this.ninoSeleccionado,
    this.peso,
    this.talla,
    this.imagePath,
    this.saveState = const AsyncData(null),
    this.uploadResult,
    this.offlineSaved = false,
  });

  bool get canSave => ninoSeleccionado != null && imagePath != null && imagePath!.isNotEmpty;

  NuevaVisitaState copyWith({
    NinoModel?        ninoSeleccionado,
    double?           peso,
    double?           talla,
    String?           imagePath,
    AsyncValue<void>? saveState,
    UploadResult?     uploadResult,
    bool?             offlineSaved,
    bool              clearImage  = false,
    bool              clearResult = false,
  }) => NuevaVisitaState(
    ninoSeleccionado: ninoSeleccionado ?? this.ninoSeleccionado,
    peso:             peso             ?? this.peso,
    talla:            talla            ?? this.talla,
    imagePath:        clearImage  ? null : (imagePath ?? this.imagePath),
    saveState:        saveState        ?? this.saveState,
    uploadResult:     clearResult ? null : (uploadResult ?? this.uploadResult),
    offlineSaved:     clearResult ? false : (offlineSaved ?? this.offlineSaved),
  );
}

final nuevaVisitaProvider =
    StateNotifierProvider.autoDispose<NuevaVisitaNotifier, NuevaVisitaState>(
  (ref) => NuevaVisitaNotifier(
    ref.read(dbProvider).visitDao,
    ref.read(apiClientProvider),
  ),
);

class NuevaVisitaNotifier extends StateNotifier<NuevaVisitaState> {
  final VisitDao  _dao;
  final ApiClient _api;
  static const _uuid = Uuid();

  NuevaVisitaNotifier(this._dao, this._api) : super(const NuevaVisitaState());

  void selectNino(NinoModel nino) =>
      state = state.copyWith(ninoSeleccionado: nino, clearImage: true, clearResult: true);

  void reset() => state = const NuevaVisitaState();

  void setPeso(double? v)     => state = state.copyWith(peso: v);
  void setTalla(double? v)    => state = state.copyWith(talla: v);
  void setImagePath(String p) => state = state.copyWith(
      imagePath: p, clearImage: p.isEmpty);

  // Returns true si se subió online con resultado IA, false si se guardó offline.
  Future<bool> guardarYSubir() async {
    if (!state.canSave) return false;
    state = state.copyWith(saveState: const AsyncLoading());
    try {
      final syncId  = _uuid.v4();
      final now     = DateTime.now();
      final dateStr = '${now.year}-'
          '${now.month.toString().padLeft(2, '0')}-'
          '${now.day.toString().padLeft(2, '0')}';

      // 1. Crear visita en el servidor
      final visitaRes = await _api.createVisita({
        'childId':   state.ninoSeleccionado!.id,
        'visitDate': dateStr,
        'syncUuid':  syncId,
      });
      final visitaId = visitaRes['id'] as String;

      // 2. Subir imagen → IA valida calidad en el servidor
      final uploadRes = await _api.uploadImagen(
        visitaId:  visitaId,
        imagePath: state.imagePath!,
      );
      final failedReasons = (uploadRes['failedReasons'] as List<dynamic>?)
          ?.map((e) => e.toString())
          .toList() ?? [];

      // 3. Obtener resultado completo del análisis de anemia (con reintentos)
      String? pallorLevel;
      String? riskLevel;
      String? recommendedAction;
      String? confiabilidadNivel;
      bool?   sugerirRecaptura;
      try {
        Map<String, dynamic>? resultado;
        for (var i = 0; i < 5; i++) {
          await Future.delayed(const Duration(milliseconds: 800));
          resultado = await _api.getResultadoIa(visitaId);
          if (resultado['estado'] == 'CLASIFICADO') break;
        }
        if (resultado != null && resultado['estado'] == 'CLASIFICADO') {
          pallorLevel        = resultado['pallorLevel']        as String?;
          riskLevel          = resultado['riskLevel']          as String?;
          recommendedAction  = resultado['recommendedAction']  as String?;
          confiabilidadNivel = resultado['confiabilidadNivel'] as String?;
          sugerirRecaptura   = resultado['sugerirRecaptura']   as bool?;
        }
      } catch (_) {}

      // 4. Guardar localmente como respaldo
      await _dao.upsert(LocalVisitsCompanion(
        id:        Value(syncId),
        syncUuid:  Value(visitaId),
        ninoId:    Value(state.ninoSeleccionado!.id),
        peso:      Value(state.peso),
        talla:     Value(state.talla),
        imagePath: Value(state.imagePath),
        createdAt: Value(now),
      ));

      state = state.copyWith(
        saveState:    const AsyncData(null),
        uploadResult: UploadResult(
          visitaId:          visitaId,
          imageValid:        uploadRes['valid'] as bool? ?? false,
          qualityScore:      (uploadRes['qualityScore'] as num?)?.toDouble() ?? 0.0,
          analisisEncolado:  uploadRes['analisisEncolado'] as bool? ?? false,
          failedReasons:     failedReasons,
          pallorLevel:       pallorLevel,
          riskLevel:         riskLevel,
          recommendedAction: recommendedAction,
          confiabilidadNivel: confiabilidadNivel,
          sugerirRecaptura:   sugerirRecaptura,
        ),
      );
      return true;
    } catch (_) {
      // Fallback: guardar solo offline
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
        state = state.copyWith(saveState: const AsyncData(null), offlineSaved: true);
      } catch (e2, st2) {
        state = state.copyWith(saveState: AsyncError(e2, st2));
      }
      return false;
    }
  }
}
