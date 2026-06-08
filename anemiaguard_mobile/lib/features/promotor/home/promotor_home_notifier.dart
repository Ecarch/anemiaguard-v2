import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/storage/app_database.dart';
import '../../../core/storage/visit_dao.dart';

class PromotorHomeState {
  final int  pendingSyncCount;
  final bool isLoading;

  const PromotorHomeState({
    this.pendingSyncCount = 0,
    this.isLoading        = true,
  });

  PromotorHomeState copyWith({int? pendingSyncCount, bool? isLoading}) =>
      PromotorHomeState(
        pendingSyncCount: pendingSyncCount ?? this.pendingSyncCount,
        isLoading:        isLoading        ?? this.isLoading,
      );
}

final promotorHomeProvider =
    StateNotifierProvider.autoDispose<PromotorHomeNotifier, PromotorHomeState>(
  (ref) => PromotorHomeNotifier(ref.read(dbProvider).visitDao),
);

class PromotorHomeNotifier extends StateNotifier<PromotorHomeState> {
  final VisitDao _dao;

  PromotorHomeNotifier(this._dao) : super(const PromotorHomeState()) {
    _load();
  }

  Future<void> _load() async {
    final count = await _dao.countUnsynced();
    state = state.copyWith(pendingSyncCount: count, isLoading: false);
  }

  Future<void> refresh() => _load();
}
