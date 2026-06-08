import 'package:drift/drift.dart';
import 'app_database.dart';

part 'visit_dao.g.dart';

@DriftAccessor(tables: [LocalVisits])
class VisitDao extends DatabaseAccessor<AppDatabase> with _$VisitDaoMixin {
  VisitDao(super.db);

  Future<List<LocalVisit>> findUnsyncedVisits() =>
      (select(localVisits)..where((t) => t.isSynced.equals(false))).get();

  Future<List<LocalVisit>> findAll() => select(localVisits).get();

  Future<void> upsert(LocalVisitsCompanion entry) =>
      into(localVisits).insertOnConflictUpdate(entry);

  Future<void> markSynced(String id) =>
      (update(localVisits)..where((t) => t.id.equals(id)))
          .write(const LocalVisitsCompanion(isSynced: Value(true)));

  Future<int> countUnsynced() async {
    final rows = await findUnsyncedVisits();
    return rows.length;
  }
}
