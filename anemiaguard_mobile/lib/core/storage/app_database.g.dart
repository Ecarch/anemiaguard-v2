// GENERATED CODE - DO NOT MODIFY BY HAND

part of 'app_database.dart';

// ignore_for_file: type=lint
class $LocalVisitsTable extends LocalVisits
    with TableInfo<$LocalVisitsTable, LocalVisit> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $LocalVisitsTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
      'id', aliasedName, false,
      type: DriftSqlType.string, requiredDuringInsert: true);
  static const VerificationMeta _syncUuidMeta =
      const VerificationMeta('syncUuid');
  @override
  late final GeneratedColumn<String> syncUuid = GeneratedColumn<String>(
      'sync_uuid', aliasedName, false,
      type: DriftSqlType.string,
      requiredDuringInsert: true,
      defaultConstraints: GeneratedColumn.constraintIsAlways('UNIQUE'));
  static const VerificationMeta _ninoIdMeta = const VerificationMeta('ninoId');
  @override
  late final GeneratedColumn<String> ninoId = GeneratedColumn<String>(
      'nino_id', aliasedName, false,
      type: DriftSqlType.string, requiredDuringInsert: true);
  static const VerificationMeta _pesoMeta = const VerificationMeta('peso');
  @override
  late final GeneratedColumn<double> peso = GeneratedColumn<double>(
      'peso', aliasedName, true,
      type: DriftSqlType.double, requiredDuringInsert: false);
  static const VerificationMeta _tallaMeta = const VerificationMeta('talla');
  @override
  late final GeneratedColumn<double> talla = GeneratedColumn<double>(
      'talla', aliasedName, true,
      type: DriftSqlType.double, requiredDuringInsert: false);
  static const VerificationMeta _imagePathMeta =
      const VerificationMeta('imagePath');
  @override
  late final GeneratedColumn<String> imagePath = GeneratedColumn<String>(
      'image_path', aliasedName, true,
      type: DriftSqlType.string, requiredDuringInsert: false);
  static const VerificationMeta _isSyncedMeta =
      const VerificationMeta('isSynced');
  @override
  late final GeneratedColumn<bool> isSynced = GeneratedColumn<bool>(
      'is_synced', aliasedName, false,
      type: DriftSqlType.bool,
      requiredDuringInsert: false,
      defaultConstraints:
          GeneratedColumn.constraintIsAlways('CHECK ("is_synced" IN (0, 1))'),
      defaultValue: const Constant(false));
  static const VerificationMeta _createdAtMeta =
      const VerificationMeta('createdAt');
  @override
  late final GeneratedColumn<DateTime> createdAt = GeneratedColumn<DateTime>(
      'created_at', aliasedName, false,
      type: DriftSqlType.dateTime, requiredDuringInsert: true);
  @override
  List<GeneratedColumn> get $columns =>
      [id, syncUuid, ninoId, peso, talla, imagePath, isSynced, createdAt];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'local_visits';
  @override
  VerificationContext validateIntegrity(Insertable<LocalVisit> instance,
      {bool isInserting = false}) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('sync_uuid')) {
      context.handle(_syncUuidMeta,
          syncUuid.isAcceptableOrUnknown(data['sync_uuid']!, _syncUuidMeta));
    } else if (isInserting) {
      context.missing(_syncUuidMeta);
    }
    if (data.containsKey('nino_id')) {
      context.handle(_ninoIdMeta,
          ninoId.isAcceptableOrUnknown(data['nino_id']!, _ninoIdMeta));
    } else if (isInserting) {
      context.missing(_ninoIdMeta);
    }
    if (data.containsKey('peso')) {
      context.handle(
          _pesoMeta, peso.isAcceptableOrUnknown(data['peso']!, _pesoMeta));
    }
    if (data.containsKey('talla')) {
      context.handle(
          _tallaMeta, talla.isAcceptableOrUnknown(data['talla']!, _tallaMeta));
    }
    if (data.containsKey('image_path')) {
      context.handle(_imagePathMeta,
          imagePath.isAcceptableOrUnknown(data['image_path']!, _imagePathMeta));
    }
    if (data.containsKey('is_synced')) {
      context.handle(_isSyncedMeta,
          isSynced.isAcceptableOrUnknown(data['is_synced']!, _isSyncedMeta));
    }
    if (data.containsKey('created_at')) {
      context.handle(_createdAtMeta,
          createdAt.isAcceptableOrUnknown(data['created_at']!, _createdAtMeta));
    } else if (isInserting) {
      context.missing(_createdAtMeta);
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  LocalVisit map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return LocalVisit(
      id: attachedDatabase.typeMapping
          .read(DriftSqlType.string, data['${effectivePrefix}id'])!,
      syncUuid: attachedDatabase.typeMapping
          .read(DriftSqlType.string, data['${effectivePrefix}sync_uuid'])!,
      ninoId: attachedDatabase.typeMapping
          .read(DriftSqlType.string, data['${effectivePrefix}nino_id'])!,
      peso: attachedDatabase.typeMapping
          .read(DriftSqlType.double, data['${effectivePrefix}peso']),
      talla: attachedDatabase.typeMapping
          .read(DriftSqlType.double, data['${effectivePrefix}talla']),
      imagePath: attachedDatabase.typeMapping
          .read(DriftSqlType.string, data['${effectivePrefix}image_path']),
      isSynced: attachedDatabase.typeMapping
          .read(DriftSqlType.bool, data['${effectivePrefix}is_synced'])!,
      createdAt: attachedDatabase.typeMapping
          .read(DriftSqlType.dateTime, data['${effectivePrefix}created_at'])!,
    );
  }

  @override
  $LocalVisitsTable createAlias(String alias) {
    return $LocalVisitsTable(attachedDatabase, alias);
  }
}

class LocalVisit extends DataClass implements Insertable<LocalVisit> {
  final String id;
  final String syncUuid;
  final String ninoId;
  final double? peso;
  final double? talla;
  final String? imagePath;
  final bool isSynced;
  final DateTime createdAt;
  const LocalVisit(
      {required this.id,
      required this.syncUuid,
      required this.ninoId,
      this.peso,
      this.talla,
      this.imagePath,
      required this.isSynced,
      required this.createdAt});
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<String>(id);
    map['sync_uuid'] = Variable<String>(syncUuid);
    map['nino_id'] = Variable<String>(ninoId);
    if (!nullToAbsent || peso != null) {
      map['peso'] = Variable<double>(peso);
    }
    if (!nullToAbsent || talla != null) {
      map['talla'] = Variable<double>(talla);
    }
    if (!nullToAbsent || imagePath != null) {
      map['image_path'] = Variable<String>(imagePath);
    }
    map['is_synced'] = Variable<bool>(isSynced);
    map['created_at'] = Variable<DateTime>(createdAt);
    return map;
  }

  LocalVisitsCompanion toCompanion(bool nullToAbsent) {
    return LocalVisitsCompanion(
      id: Value(id),
      syncUuid: Value(syncUuid),
      ninoId: Value(ninoId),
      peso: peso == null && nullToAbsent ? const Value.absent() : Value(peso),
      talla:
          talla == null && nullToAbsent ? const Value.absent() : Value(talla),
      imagePath: imagePath == null && nullToAbsent
          ? const Value.absent()
          : Value(imagePath),
      isSynced: Value(isSynced),
      createdAt: Value(createdAt),
    );
  }

  factory LocalVisit.fromJson(Map<String, dynamic> json,
      {ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return LocalVisit(
      id: serializer.fromJson<String>(json['id']),
      syncUuid: serializer.fromJson<String>(json['syncUuid']),
      ninoId: serializer.fromJson<String>(json['ninoId']),
      peso: serializer.fromJson<double?>(json['peso']),
      talla: serializer.fromJson<double?>(json['talla']),
      imagePath: serializer.fromJson<String?>(json['imagePath']),
      isSynced: serializer.fromJson<bool>(json['isSynced']),
      createdAt: serializer.fromJson<DateTime>(json['createdAt']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<String>(id),
      'syncUuid': serializer.toJson<String>(syncUuid),
      'ninoId': serializer.toJson<String>(ninoId),
      'peso': serializer.toJson<double?>(peso),
      'talla': serializer.toJson<double?>(talla),
      'imagePath': serializer.toJson<String?>(imagePath),
      'isSynced': serializer.toJson<bool>(isSynced),
      'createdAt': serializer.toJson<DateTime>(createdAt),
    };
  }

  LocalVisit copyWith(
          {String? id,
          String? syncUuid,
          String? ninoId,
          Value<double?> peso = const Value.absent(),
          Value<double?> talla = const Value.absent(),
          Value<String?> imagePath = const Value.absent(),
          bool? isSynced,
          DateTime? createdAt}) =>
      LocalVisit(
        id: id ?? this.id,
        syncUuid: syncUuid ?? this.syncUuid,
        ninoId: ninoId ?? this.ninoId,
        peso: peso.present ? peso.value : this.peso,
        talla: talla.present ? talla.value : this.talla,
        imagePath: imagePath.present ? imagePath.value : this.imagePath,
        isSynced: isSynced ?? this.isSynced,
        createdAt: createdAt ?? this.createdAt,
      );
  LocalVisit copyWithCompanion(LocalVisitsCompanion data) {
    return LocalVisit(
      id: data.id.present ? data.id.value : this.id,
      syncUuid: data.syncUuid.present ? data.syncUuid.value : this.syncUuid,
      ninoId: data.ninoId.present ? data.ninoId.value : this.ninoId,
      peso: data.peso.present ? data.peso.value : this.peso,
      talla: data.talla.present ? data.talla.value : this.talla,
      imagePath: data.imagePath.present ? data.imagePath.value : this.imagePath,
      isSynced: data.isSynced.present ? data.isSynced.value : this.isSynced,
      createdAt: data.createdAt.present ? data.createdAt.value : this.createdAt,
    );
  }

  @override
  String toString() {
    return (StringBuffer('LocalVisit(')
          ..write('id: $id, ')
          ..write('syncUuid: $syncUuid, ')
          ..write('ninoId: $ninoId, ')
          ..write('peso: $peso, ')
          ..write('talla: $talla, ')
          ..write('imagePath: $imagePath, ')
          ..write('isSynced: $isSynced, ')
          ..write('createdAt: $createdAt')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(
      id, syncUuid, ninoId, peso, talla, imagePath, isSynced, createdAt);
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is LocalVisit &&
          other.id == this.id &&
          other.syncUuid == this.syncUuid &&
          other.ninoId == this.ninoId &&
          other.peso == this.peso &&
          other.talla == this.talla &&
          other.imagePath == this.imagePath &&
          other.isSynced == this.isSynced &&
          other.createdAt == this.createdAt);
}

class LocalVisitsCompanion extends UpdateCompanion<LocalVisit> {
  final Value<String> id;
  final Value<String> syncUuid;
  final Value<String> ninoId;
  final Value<double?> peso;
  final Value<double?> talla;
  final Value<String?> imagePath;
  final Value<bool> isSynced;
  final Value<DateTime> createdAt;
  final Value<int> rowid;
  const LocalVisitsCompanion({
    this.id = const Value.absent(),
    this.syncUuid = const Value.absent(),
    this.ninoId = const Value.absent(),
    this.peso = const Value.absent(),
    this.talla = const Value.absent(),
    this.imagePath = const Value.absent(),
    this.isSynced = const Value.absent(),
    this.createdAt = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  LocalVisitsCompanion.insert({
    required String id,
    required String syncUuid,
    required String ninoId,
    this.peso = const Value.absent(),
    this.talla = const Value.absent(),
    this.imagePath = const Value.absent(),
    this.isSynced = const Value.absent(),
    required DateTime createdAt,
    this.rowid = const Value.absent(),
  })  : id = Value(id),
        syncUuid = Value(syncUuid),
        ninoId = Value(ninoId),
        createdAt = Value(createdAt);
  static Insertable<LocalVisit> custom({
    Expression<String>? id,
    Expression<String>? syncUuid,
    Expression<String>? ninoId,
    Expression<double>? peso,
    Expression<double>? talla,
    Expression<String>? imagePath,
    Expression<bool>? isSynced,
    Expression<DateTime>? createdAt,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (syncUuid != null) 'sync_uuid': syncUuid,
      if (ninoId != null) 'nino_id': ninoId,
      if (peso != null) 'peso': peso,
      if (talla != null) 'talla': talla,
      if (imagePath != null) 'image_path': imagePath,
      if (isSynced != null) 'is_synced': isSynced,
      if (createdAt != null) 'created_at': createdAt,
      if (rowid != null) 'rowid': rowid,
    });
  }

  LocalVisitsCompanion copyWith(
      {Value<String>? id,
      Value<String>? syncUuid,
      Value<String>? ninoId,
      Value<double?>? peso,
      Value<double?>? talla,
      Value<String?>? imagePath,
      Value<bool>? isSynced,
      Value<DateTime>? createdAt,
      Value<int>? rowid}) {
    return LocalVisitsCompanion(
      id: id ?? this.id,
      syncUuid: syncUuid ?? this.syncUuid,
      ninoId: ninoId ?? this.ninoId,
      peso: peso ?? this.peso,
      talla: talla ?? this.talla,
      imagePath: imagePath ?? this.imagePath,
      isSynced: isSynced ?? this.isSynced,
      createdAt: createdAt ?? this.createdAt,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (syncUuid.present) {
      map['sync_uuid'] = Variable<String>(syncUuid.value);
    }
    if (ninoId.present) {
      map['nino_id'] = Variable<String>(ninoId.value);
    }
    if (peso.present) {
      map['peso'] = Variable<double>(peso.value);
    }
    if (talla.present) {
      map['talla'] = Variable<double>(talla.value);
    }
    if (imagePath.present) {
      map['image_path'] = Variable<String>(imagePath.value);
    }
    if (isSynced.present) {
      map['is_synced'] = Variable<bool>(isSynced.value);
    }
    if (createdAt.present) {
      map['created_at'] = Variable<DateTime>(createdAt.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('LocalVisitsCompanion(')
          ..write('id: $id, ')
          ..write('syncUuid: $syncUuid, ')
          ..write('ninoId: $ninoId, ')
          ..write('peso: $peso, ')
          ..write('talla: $talla, ')
          ..write('imagePath: $imagePath, ')
          ..write('isSynced: $isSynced, ')
          ..write('createdAt: $createdAt, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

abstract class _$AppDatabase extends GeneratedDatabase {
  _$AppDatabase(QueryExecutor e) : super(e);
  $AppDatabaseManager get managers => $AppDatabaseManager(this);
  late final $LocalVisitsTable localVisits = $LocalVisitsTable(this);
  late final VisitDao visitDao = VisitDao(this as AppDatabase);
  @override
  Iterable<TableInfo<Table, Object?>> get allTables =>
      allSchemaEntities.whereType<TableInfo<Table, Object?>>();
  @override
  List<DatabaseSchemaEntity> get allSchemaEntities => [localVisits];
}

typedef $$LocalVisitsTableCreateCompanionBuilder = LocalVisitsCompanion
    Function({
  required String id,
  required String syncUuid,
  required String ninoId,
  Value<double?> peso,
  Value<double?> talla,
  Value<String?> imagePath,
  Value<bool> isSynced,
  required DateTime createdAt,
  Value<int> rowid,
});
typedef $$LocalVisitsTableUpdateCompanionBuilder = LocalVisitsCompanion
    Function({
  Value<String> id,
  Value<String> syncUuid,
  Value<String> ninoId,
  Value<double?> peso,
  Value<double?> talla,
  Value<String?> imagePath,
  Value<bool> isSynced,
  Value<DateTime> createdAt,
  Value<int> rowid,
});

class $$LocalVisitsTableFilterComposer
    extends Composer<_$AppDatabase, $LocalVisitsTable> {
  $$LocalVisitsTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get id => $composableBuilder(
      column: $table.id, builder: (column) => ColumnFilters(column));

  ColumnFilters<String> get syncUuid => $composableBuilder(
      column: $table.syncUuid, builder: (column) => ColumnFilters(column));

  ColumnFilters<String> get ninoId => $composableBuilder(
      column: $table.ninoId, builder: (column) => ColumnFilters(column));

  ColumnFilters<double> get peso => $composableBuilder(
      column: $table.peso, builder: (column) => ColumnFilters(column));

  ColumnFilters<double> get talla => $composableBuilder(
      column: $table.talla, builder: (column) => ColumnFilters(column));

  ColumnFilters<String> get imagePath => $composableBuilder(
      column: $table.imagePath, builder: (column) => ColumnFilters(column));

  ColumnFilters<bool> get isSynced => $composableBuilder(
      column: $table.isSynced, builder: (column) => ColumnFilters(column));

  ColumnFilters<DateTime> get createdAt => $composableBuilder(
      column: $table.createdAt, builder: (column) => ColumnFilters(column));
}

class $$LocalVisitsTableOrderingComposer
    extends Composer<_$AppDatabase, $LocalVisitsTable> {
  $$LocalVisitsTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get id => $composableBuilder(
      column: $table.id, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<String> get syncUuid => $composableBuilder(
      column: $table.syncUuid, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<String> get ninoId => $composableBuilder(
      column: $table.ninoId, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<double> get peso => $composableBuilder(
      column: $table.peso, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<double> get talla => $composableBuilder(
      column: $table.talla, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<String> get imagePath => $composableBuilder(
      column: $table.imagePath, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<bool> get isSynced => $composableBuilder(
      column: $table.isSynced, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<DateTime> get createdAt => $composableBuilder(
      column: $table.createdAt, builder: (column) => ColumnOrderings(column));
}

class $$LocalVisitsTableAnnotationComposer
    extends Composer<_$AppDatabase, $LocalVisitsTable> {
  $$LocalVisitsTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get id =>
      $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get syncUuid =>
      $composableBuilder(column: $table.syncUuid, builder: (column) => column);

  GeneratedColumn<String> get ninoId =>
      $composableBuilder(column: $table.ninoId, builder: (column) => column);

  GeneratedColumn<double> get peso =>
      $composableBuilder(column: $table.peso, builder: (column) => column);

  GeneratedColumn<double> get talla =>
      $composableBuilder(column: $table.talla, builder: (column) => column);

  GeneratedColumn<String> get imagePath =>
      $composableBuilder(column: $table.imagePath, builder: (column) => column);

  GeneratedColumn<bool> get isSynced =>
      $composableBuilder(column: $table.isSynced, builder: (column) => column);

  GeneratedColumn<DateTime> get createdAt =>
      $composableBuilder(column: $table.createdAt, builder: (column) => column);
}

class $$LocalVisitsTableTableManager extends RootTableManager<
    _$AppDatabase,
    $LocalVisitsTable,
    LocalVisit,
    $$LocalVisitsTableFilterComposer,
    $$LocalVisitsTableOrderingComposer,
    $$LocalVisitsTableAnnotationComposer,
    $$LocalVisitsTableCreateCompanionBuilder,
    $$LocalVisitsTableUpdateCompanionBuilder,
    (LocalVisit, BaseReferences<_$AppDatabase, $LocalVisitsTable, LocalVisit>),
    LocalVisit,
    PrefetchHooks Function()> {
  $$LocalVisitsTableTableManager(_$AppDatabase db, $LocalVisitsTable table)
      : super(TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () =>
              $$LocalVisitsTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () =>
              $$LocalVisitsTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () =>
              $$LocalVisitsTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback: ({
            Value<String> id = const Value.absent(),
            Value<String> syncUuid = const Value.absent(),
            Value<String> ninoId = const Value.absent(),
            Value<double?> peso = const Value.absent(),
            Value<double?> talla = const Value.absent(),
            Value<String?> imagePath = const Value.absent(),
            Value<bool> isSynced = const Value.absent(),
            Value<DateTime> createdAt = const Value.absent(),
            Value<int> rowid = const Value.absent(),
          }) =>
              LocalVisitsCompanion(
            id: id,
            syncUuid: syncUuid,
            ninoId: ninoId,
            peso: peso,
            talla: talla,
            imagePath: imagePath,
            isSynced: isSynced,
            createdAt: createdAt,
            rowid: rowid,
          ),
          createCompanionCallback: ({
            required String id,
            required String syncUuid,
            required String ninoId,
            Value<double?> peso = const Value.absent(),
            Value<double?> talla = const Value.absent(),
            Value<String?> imagePath = const Value.absent(),
            Value<bool> isSynced = const Value.absent(),
            required DateTime createdAt,
            Value<int> rowid = const Value.absent(),
          }) =>
              LocalVisitsCompanion.insert(
            id: id,
            syncUuid: syncUuid,
            ninoId: ninoId,
            peso: peso,
            talla: talla,
            imagePath: imagePath,
            isSynced: isSynced,
            createdAt: createdAt,
            rowid: rowid,
          ),
          withReferenceMapper: (p0) => p0
              .map((e) => (e.readTable(table), BaseReferences(db, table, e)))
              .toList(),
          prefetchHooksCallback: null,
        ));
}

typedef $$LocalVisitsTableProcessedTableManager = ProcessedTableManager<
    _$AppDatabase,
    $LocalVisitsTable,
    LocalVisit,
    $$LocalVisitsTableFilterComposer,
    $$LocalVisitsTableOrderingComposer,
    $$LocalVisitsTableAnnotationComposer,
    $$LocalVisitsTableCreateCompanionBuilder,
    $$LocalVisitsTableUpdateCompanionBuilder,
    (LocalVisit, BaseReferences<_$AppDatabase, $LocalVisitsTable, LocalVisit>),
    LocalVisit,
    PrefetchHooks Function()>;

class $AppDatabaseManager {
  final _$AppDatabase _db;
  $AppDatabaseManager(this._db);
  $$LocalVisitsTableTableManager get localVisits =>
      $$LocalVisitsTableTableManager(_db, _db.localVisits);
}
