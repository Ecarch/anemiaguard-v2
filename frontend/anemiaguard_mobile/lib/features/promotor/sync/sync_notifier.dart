import 'package:connectivity_plus/connectivity_plus.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/network/api_client.dart';
import '../../../core/storage/app_database.dart';
import '../../../core/storage/visit_dao.dart';

/// Injectable connectivity checker — returns true when the device is online.
/// Defaults to the real [Connectivity] implementation; can be overridden in
/// tests without touching any platform channel.
typedef ConnectivityChecker = Future<bool> Function();

Future<bool> _defaultConnectivityChecker() async {
  final result = await Connectivity().checkConnectivity();
  return !result.contains(ConnectivityResult.none);
}

class SyncState {
  final List<LocalVisit>  pendingVisits;
  final bool              isLoading;
  final bool              isOnline;
  final AsyncValue<void>? syncResult;

  const SyncState({
    this.pendingVisits = const [],
    this.isLoading     = true,
    this.isOnline      = false,
    this.syncResult,
  });

  SyncState copyWith({
    List<LocalVisit>?  pendingVisits,
    bool?              isLoading,
    bool?              isOnline,
    AsyncValue<void>?  syncResult,
  }) => SyncState(
    pendingVisits: pendingVisits ?? this.pendingVisits,
    isLoading:     isLoading     ?? this.isLoading,
    isOnline:      isOnline      ?? this.isOnline,
    syncResult:    syncResult    ?? this.syncResult,
  );
}

final syncProvider =
    StateNotifierProvider.autoDispose<SyncNotifier, SyncState>(
  (ref) => SyncNotifier(
    ref.read(dbProvider).visitDao,
    ref.read(apiClientProvider),
  ),
);

class SyncNotifier extends StateNotifier<SyncState> {
  final VisitDao             _dao;
  final ApiClient            _api;
  final ConnectivityChecker  _isOnline;

  SyncNotifier(
    this._dao,
    this._api, {
    ConnectivityChecker? connectivityChecker,
  })  : _isOnline = connectivityChecker ?? _defaultConnectivityChecker,
        super(const SyncState()) {
    _load();
  }

  Future<void> _load() async {
    final pending  = await _dao.findUnsyncedVisits();
    final isOnline = await _isOnline();
    state = state.copyWith(
      pendingVisits: pending,
      isLoading:     false,
      isOnline:      isOnline,
    );
    if (isOnline && pending.isNotEmpty) {
      sync(); // fire and forget — auto-sync on open when conditions met
    }
  }

  Future<void> refresh() {
    state = const SyncState();
    return _load();
  }

  Future<void> sync() async {
    final online = await _isOnline();
    if (!online || state.pendingVisits.isEmpty) return;
    state = state.copyWith(isOnline: online, syncResult: const AsyncLoading());
    try {
      final items = state.pendingVisits.map((v) => {
        'syncUuid':  v.syncUuid,
        'childId':   v.ninoId,
        'visitDate': '${v.createdAt.year}-'
            '${v.createdAt.month.toString().padLeft(2, '0')}-'
            '${v.createdAt.day.toString().padLeft(2, '0')}',
        if (v.peso  != null) 'weightKg': v.peso,
        if (v.talla != null) 'heightCm': v.talla,
      }).toList();
      await _api.syncVisitas(items);
      for (final v in state.pendingVisits) {
        await _dao.markSynced(v.id);
      }
      state = state.copyWith(
        pendingVisits: [],
        syncResult:    const AsyncData(null),
      );
    } catch (e, st) {
      state = state.copyWith(syncResult: AsyncError(e, st));
    }
  }
}
