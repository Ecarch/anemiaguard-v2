import 'dart:io';
import 'package:drift/drift.dart';
import 'package:drift/native.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';
import 'visit_dao.dart';

part 'app_database.g.dart';

class LocalVisits extends Table {
  TextColumn     get id        => text()();
  TextColumn     get syncUuid  => text().unique()();
  TextColumn     get ninoId    => text()();
  RealColumn     get peso       => real().nullable()();
  RealColumn     get talla      => real().nullable()();
  TextColumn     get imagePath  => text().nullable()();
  BoolColumn     get isSynced  => boolean().withDefault(const Constant(false))();
  DateTimeColumn get createdAt => dateTime()();

  @override
  Set<Column> get primaryKey => {id};
}

@DriftDatabase(tables: [LocalVisits], daos: [VisitDao])
class AppDatabase extends _$AppDatabase {
  AppDatabase() : super(_openConnection());

  @override
  int get schemaVersion => 1;
}

LazyDatabase _openConnection() {
  return LazyDatabase(() async {
    final dir  = await getApplicationDocumentsDirectory();
    final file = File(p.join(dir.path, 'anemiaguard.db'));
    return NativeDatabase.createInBackground(file);
  });
}

final dbProvider = Provider<AppDatabase>((ref) => AppDatabase());
